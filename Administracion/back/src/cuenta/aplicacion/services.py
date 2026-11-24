"""Reglas de negocio de autenticación del personal (sesión, recuperación y activación de la cuenta). No conoce HTTP."""
import logging
import secrets
from datetime import timedelta

from django.contrib.auth.hashers import check_password, make_password
from django.contrib.auth.password_validation import validate_password
from django.conf import settings
from django.contrib.auth.tokens import default_token_generator
from django.core import signing
from django.core.exceptions import ValidationError as DjangoValidationError
from django.utils import timezone
from rest_framework.exceptions import Throttled, ValidationError
from rest_framework_simplejwt.exceptions import TokenError

from bitacora.aplicacion import services as bitacora
from bitacora.aplicacion.seguridad import registrar_evento
from bitacora.persistencia.models import TipoEvento, TipoEventoSeguridad
from core.identificadores import extraer_codigo

from cuenta.aplicacion.correos import enviar_codigo_activacion, enviar_codigo_recuperacion
from cuenta.dominio.excepciones import (
    ClinicaInactiva,
    CodigoInvalido,
    CredencialesInvalidas,
    CuentaBloqueada,
    CuentaInactiva,
    RestablecimientoInvalido,
    SesionInvalida,
)
from cuenta.persistencia.models import Administrador, CodigoRecuperacion, IntentoInicioSesion
from cuenta.aplicacion.tokens import TokenPikaFit, emitir_tokens

# Eventos de seguridad: nunca se registran contraseñas, códigos ni correos completos
seguridad = logging.getLogger("cuenta.seguridad")

# Recuperación de contraseña. La vigencia sale del .env (RECUPERACION_MINUTOS); los intentos y el bloqueo del inicio
# de sesión son parámetros que ajusta el administrador (HU-060)
DIGITOS_CODIGO = 6
REENVIO_SEGUNDOS = 60  # espera mínima entre dos códigos para el mismo correo
INTENTOS_MAXIMOS = 5  # al agotarlos el código se elimina y hay que pedir otro
SAL_RESTABLECIMIENTO = "cuenta.restablecimiento"  # separa esta firma de cualquier otra que use SECRET_KEY


# Utilidades internas
def _normalizar(correo):
    return correo.strip().lower()


def _buscar_por_codigo(texto):
    """Acepta el identificador completo (slug-codigo) o solo el código; formato inválido equivale a no encontrado."""
    codigo = extraer_codigo(texto)
    if codigo is None:
        return None
    return Administrador.objects.filter(codigo=codigo).first()


def _enmascarar(correo):
    """admin.gimnasio@pikafit.pe -> ad***@pikafit.pe: permite seguir un caso en el log sin exponer el correo."""
    usuario, _, dominio = correo.partition("@")
    return f"{usuario[:2]}***@{dominio}"


def _generar_codigo_numerico():
    """6 dígitos aleatorios criptográficamente seguros; puede empezar en 0."""
    return "".join(secrets.choice("0123456789") for _ in range(DIGITOS_CODIGO))


def _vigencia_segundos():
    """Vigencia del código y de la autorización, en segundos (RECUPERACION_MINUTOS del .env)."""
    return settings.PASSWORD_RESET_TIMEOUT


def _vigencia_activacion_segundos():
    """Vigencia del código de activación de una cuenta nueva, en segundos (ACTIVACION_HORAS del .env)."""
    return settings.ACTIVACION_HORAS * 3600


def _intentos_inicio_maximos():
    """Fallos seguidos permitidos por correo desde una misma IP antes del bloqueo (BLOQUEO_INTENTOS del .env)."""
    return settings.BLOQUEO_INTENTOS


def _intentos_cuenta_maximos():
    """Fallos permitidos por correo sumando todas las IP (BLOQUEO_INTENTOS_CUENTA del .env)."""
    return settings.BLOQUEO_INTENTOS_CUENTA


def _bloqueo_inicio_minutos():
    """Minutos de bloqueo tras los intentos fallidos; también es la ventana: los fallos más antiguos no cuentan."""
    return settings.BLOQUEO_MINUTOS


# Intentos fallidos de inicio de sesión: un registro por correo + IP y otro por correo en todas las IP
def _registros_de_fallos(correo, ip):
    """{"ip": registro o None, "cuenta": registro o None} del correo."""
    return {
        "ip": IntentoInicioSesion.objects.filter(correo=correo, ip=ip).first(),
        "cuenta": IntentoInicioSesion.objects.filter(correo=correo, ip=IntentoInicioSesion.TODAS_LAS_IP).first(),
    }


def _comprobar_bloqueo(correo, ip):
    """Rechaza si el correo está bloqueado desde esta IP o en todas; si no, devuelve sus registros de fallos."""
    registros = _registros_de_fallos(correo, ip)
    ahora = timezone.now()
    vigentes = [r.bloqueado_hasta for r in registros.values() if r is not None and r.bloqueado_hasta
                and r.bloqueado_hasta > ahora]
    if vigentes:
        segundos = int((max(vigentes) - ahora).total_seconds()) + 1
        seguridad.warning("Inicio de sesión rechazado: correo bloqueado temporalmente (%s, IP %s)",
                          _enmascarar(correo), ip)
        raise CuentaBloqueada(segundos)  # mismo mensaje para los dos bloqueos
    return registros


def _sumar_fallo(registro, correo, ip, maximo, ahora):
    """Suma un fallo al registro (lo crea si no hay); devuelve True si con este fallo queda bloqueado."""
    ventana = timedelta(minutes=_bloqueo_inicio_minutos())
    if registro is None:
        registro = IntentoInicioSesion(correo=correo, ip=ip)
    elif registro.fecha_ultimo_fallo is None or ahora - registro.fecha_ultimo_fallo > ventana:
        registro.fallidos = 0  # los fallos fuera de la ventana no se acumulan
    registro.fallidos += 1
    registro.fecha_ultimo_fallo = ahora
    registro.expira = ahora + ventana
    bloqueado = registro.fallidos >= maximo
    if bloqueado:
        registro.bloqueado_hasta = ahora + ventana
        registro.fallidos = 0
    registro.save()
    return bloqueado


def _registrar_fallo(correo, ip, registros):
    """Suma el fallo desde esta IP y en todas las IP; al llegar a un tope bloquea y lo deja en eventos_seguridad."""
    ahora = timezone.now()
    oculto = _enmascarar(correo)
    minutos = _bloqueo_inicio_minutos()
    if _sumar_fallo(registros["ip"], correo, ip, _intentos_inicio_maximos(), ahora):
        seguridad.warning("Correo bloqueado %s minutos desde la IP %s por %s intentos fallidos seguidos (%s)",
                          minutos, ip, _intentos_inicio_maximos(), oculto)
        registrar_evento(TipoEventoSeguridad.BLOQUEO_CORREO_IP, ip, correo=oculto)
    if _sumar_fallo(registros["cuenta"], correo, IntentoInicioSesion.TODAS_LAS_IP, _intentos_cuenta_maximos(), ahora):
        seguridad.warning("Correo bloqueado %s minutos en todas las IP por %s intentos fallidos (%s)",
                          minutos, _intentos_cuenta_maximos(), oculto)
        registrar_evento(TipoEventoSeguridad.BLOQUEO_CORREO, ip, correo=oculto)


def _borrar_fallos(correo):
    """Inicio correcto o contraseña nueva: los fallos y bloqueos del correo (en todas las IP) ya no cuentan."""
    IntentoInicioSesion.objects.filter(correo=correo).delete()


def _clinica_activa(administrador) -> bool:
    """El personal de una clínica desactivada no entra al panel (la del gimnasio no tiene clínica)."""
    if administrador.clinica_id is None:
        return True
    from clinicas.aplicacion.services import clinica_activa  # import tardío: clinicas también usa cuenta

    return clinica_activa(administrador.clinica_id)


# Sesión
def iniciar_sesion(correo, contrasena, ip):
    """ip: la del cliente (core.red.ip_cliente), para el bloqueo por correo + IP."""
    correo = _normalizar(correo)
    registros = _comprobar_bloqueo(correo, ip)  # bloqueado: se rechaza sin revisar la contraseña
    administrador = Administrador.objects.filter(correo=correo).first()
    if administrador is None:
        make_password(contrasena)  # mismo tiempo de respuesta exista o no el correo
        seguridad.warning("Inicio de sesión fallido: correo no registrado (%s)", _enmascarar(correo))
        _registrar_fallo(correo, ip, registros)
        raise CredencialesInvalidas()
    if administrador.pendiente_activacion:
        # Sin contraseña todavía: mismo mensaje y mismo tiempo que una contraseña incorrecta, para no revelar qué
        # correos tienen una cuenta por activar. La pantalla de acceso ofrece "Activar mi cuenta".
        make_password(contrasena)
        seguridad.warning("Inicio de sesión fallido: cuenta pendiente de activación (cuenta %s)", administrador.codigo)
        _registrar_fallo(correo, ip, registros)
        raise CredencialesInvalidas()
    if not administrador.check_password(contrasena):
        seguridad.warning("Inicio de sesión fallido: contraseña incorrecta (cuenta %s)", administrador.codigo)
        _registrar_fallo(correo, ip, registros)
        raise CredencialesInvalidas()
    if not administrador.activo:  # solo se informa si la contraseña es correcta
        seguridad.warning("Inicio de sesión rechazado: cuenta inactiva (cuenta %s)", administrador.codigo)
        raise CuentaInactiva()
    if not _clinica_activa(administrador):
        seguridad.warning("Inicio de sesión rechazado: clínica inactiva (cuenta %s)", administrador.codigo)
        raise ClinicaInactiva()
    if any(registros.values()):
        _borrar_fallos(correo)  # inicio correcto: los fallos anteriores ya no cuentan
    administrador.last_login = timezone.now()
    administrador.save(update_fields=["last_login"])
    seguridad.info("Inicio de sesión (cuenta %s)", administrador.codigo)
    return {**emitir_tokens(administrador), "usuario": administrador}


def renovar_sesion(token_renovacion):
    try:
        refresh = TokenPikaFit(token_renovacion)  # valida firma, vencimiento y tipo "refresh"
    except TokenError:
        seguridad.info("Renovación rechazada: token inválido o vencido")
        raise SesionInvalida()
    administrador = _buscar_por_codigo(refresh.get("user_id"))
    if (administrador is None or not administrador.activo or refresh.get("ver") != administrador.version_sesion
            or not _clinica_activa(administrador)):
        seguridad.info("Renovación rechazada: sesión cerrada o cuenta no disponible (cuenta %s)", refresh.get("user_id"))
        raise SesionInvalida()
    return emitir_tokens(administrador)["token_acceso"]  # con el rol actualizado


def cerrar_sesion(administrador):
    administrador.version_sesion += 1
    administrador.save(update_fields=["version_sesion"])
    seguridad.info("Cierre de sesión (cuenta %s)", administrador.codigo)


# Recuperación de contraseña, paso 1: enviar el código
def solicitar_recuperacion(correo):
    """
    Envía un código de 6 dígitos al correo si pertenece a una cuenta activa.
    El comportamiento es idéntico exista o no la cuenta: no revela qué correos están registrados.
    """
    correo = _normalizar(correo)
    ahora = timezone.now()
    CodigoRecuperacion.objects.filter(fecha_expiracion__lt=ahora).delete()  # limpieza de códigos vencidos

    anterior = CodigoRecuperacion.objects.filter(correo=correo).first()
    if anterior is not None:
        transcurridos = (ahora - anterior.fecha_envio).total_seconds()
        if transcurridos < REENVIO_SEGUNDOS:
            seguridad.info("Reenvío de código rechazado por espera mínima (%s)", _enmascarar(correo))
            raise Throttled(wait=REENVIO_SEGUNDOS - transcurridos)

    administrador = Administrador.objects.filter(correo=correo, activo=True).first()
    codigo = _generar_codigo_numerico()
    codigo_hash = make_password(codigo)  # se calcula siempre: mismo tiempo de respuesta exista o no la cuenta
    fecha_expiracion = ahora + timedelta(seconds=_vigencia_segundos())

    CodigoRecuperacion.objects.update_or_create(
        correo=correo,
        defaults={
            "codigo_hash": codigo_hash if administrador else "",
            "intentos": 0,
            "fecha_envio": ahora,
            "fecha_expiracion": fecha_expiracion,
        },
    )
    if administrador is not None:
        enviar_codigo_recuperacion(administrador, codigo, fecha_expiracion, _vigencia_segundos() // 60)
        seguridad.info("Código de recuperación enviado (cuenta %s)", administrador.codigo)
    else:
        seguridad.info("Código de recuperación solicitado para un correo sin cuenta activa (%s)", _enmascarar(correo))
    return {"vigencia_segundos": _vigencia_segundos(), "reenvio_segundos": REENVIO_SEGUNDOS}


# Activación de una cuenta nueva (HU-007): mismo código y mismos pasos 2 y 3 que la recuperación
def enviar_codigo_activacion_cuenta(administrador):
    """
    Envía el código de activación a una cuenta creada desde el panel y aún sin contraseña.
    La persona lo verifica y define su contraseña con los pasos 2 y 3 de la recuperación.
    Respeta la misma espera mínima entre dos códigos (429 si se pide antes).
    """
    ahora = timezone.now()
    anterior = CodigoRecuperacion.objects.filter(correo=administrador.correo).first()
    if anterior is not None:
        transcurridos = (ahora - anterior.fecha_envio).total_seconds()
        if transcurridos < REENVIO_SEGUNDOS:
            raise Throttled(wait=REENVIO_SEGUNDOS - transcurridos)

    codigo = _generar_codigo_numerico()
    vigencia = _vigencia_activacion_segundos()
    fecha_expiracion = ahora + timedelta(seconds=vigencia)
    CodigoRecuperacion.objects.update_or_create(
        correo=administrador.correo,
        defaults={
            "codigo_hash": make_password(codigo),
            "intentos": 0,
            "fecha_envio": ahora,
            "fecha_expiracion": fecha_expiracion,
        },
    )
    enviar_codigo_activacion(administrador, codigo, fecha_expiracion, settings.ACTIVACION_HORAS)
    seguridad.info("Código de activación enviado (cuenta %s)", administrador.codigo)
    return {"vigencia_segundos": vigencia, "reenvio_segundos": REENVIO_SEGUNDOS}


# Recuperación de contraseña (o activación), paso 2: verificar el código
def verificar_codigo(correo, codigo):
    """Si el código es correcto lo consume y entrega una autorización firmada para cambiar la contraseña."""
    correo = _normalizar(correo)
    registro = CodigoRecuperacion.objects.filter(correo=correo).first()

    if registro is None or not registro.codigo_hash or registro.fecha_expiracion <= timezone.now():
        make_password(codigo)  # mismo tiempo de respuesta que una verificación real
        seguridad.warning("Verificación rechazada: no hay un código vigente (%s)", _enmascarar(correo))
        raise CodigoInvalido()

    if not check_password(codigo, registro.codigo_hash):
        registro.intentos += 1
        if registro.intentos >= INTENTOS_MAXIMOS:
            registro.delete()
            seguridad.warning("Código de recuperación eliminado por intentos agotados (%s)", _enmascarar(correo))
        else:
            registro.save(update_fields=["intentos"])
            seguridad.warning("Código de recuperación incorrecto, intento %s de %s (%s)",
                              registro.intentos, INTENTOS_MAXIMOS, _enmascarar(correo))
        raise CodigoInvalido()

    registro.delete()  # un solo uso
    administrador = Administrador.objects.filter(correo=correo, activo=True).first()
    if administrador is None:  # la cuenta se desactivó después de pedir el código
        seguridad.warning("Verificación rechazada: la cuenta ya no está activa (%s)", _enmascarar(correo))
        raise CodigoInvalido()

    autorizacion = {"cuenta": administrador.codigo, "token": default_token_generator.make_token(administrador)}
    seguridad.info("Código de recuperación verificado (cuenta %s)", administrador.codigo)
    return {
        "token_restablecimiento": signing.dumps(autorizacion, salt=SAL_RESTABLECIMIENTO),
        "expira_en_segundos": _vigencia_segundos(),
    }


# Recuperación de contraseña (o activación), paso 3: definir la nueva contraseña
def restablecer_contrasena(token_restablecimiento, nueva_contrasena):
    try:
        autorizacion = signing.loads(token_restablecimiento, salt=SAL_RESTABLECIMIENTO, max_age=_vigencia_segundos())
    except signing.BadSignature:  # alterado o vencido (SignatureExpired hereda de BadSignature)
        seguridad.warning("Restablecimiento rechazado: autorización alterada o vencida")
        raise RestablecimientoInvalido()

    administrador = _buscar_por_codigo(autorizacion.get("cuenta"))
    # check_token falla si la contraseña ya cambió con esta autorización (un solo uso)
    if (administrador is None or not administrador.activo
            or not default_token_generator.check_token(administrador, autorizacion.get("token", ""))):
        seguridad.warning("Restablecimiento rechazado: autorización ya usada o cuenta no disponible (cuenta %s)",
                          autorizacion.get("cuenta"))
        raise RestablecimientoInvalido()

    try:
        validate_password(nueva_contrasena, user=administrador)
    except DjangoValidationError as error:
        raise ValidationError({"nueva_contrasena": error.messages})
    activacion = administrador.pendiente_activacion  # primera contraseña de una cuenta creada desde el panel
    administrador.set_password(nueva_contrasena)
    administrador.version_sesion += 1  # cierra las sesiones abiertas con la contraseña anterior
    administrador.save(update_fields=["password", "version_sesion"])
    # Con la contraseña nueva se levanta cualquier bloqueo por intentos fallidos (desde una IP o en todas)
    _borrar_fallos(administrador.correo)
    if activacion:
        bitacora.registrar(TipoEvento.ACTIVACION_CUENTA, administrador, administrador.codigo, "pendiente", "activo")
        seguridad.info("Cuenta activada con su código (cuenta %s)", administrador.codigo)
    else:
        seguridad.info("Contraseña restablecida y sesiones cerradas (cuenta %s)", administrador.codigo)