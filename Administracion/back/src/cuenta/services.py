"""Reglas de negocio de autenticación del personal. No conoce HTTP: recibe datos validados y lanza excepciones de dominio."""
import secrets
from datetime import timedelta

from django.conf import settings
from django.contrib.auth.hashers import check_password, make_password
from django.contrib.auth.password_validation import validate_password
from django.contrib.auth.tokens import default_token_generator
from django.core import signing
from django.core.exceptions import ValidationError as DjangoValidationError
from django.utils import timezone
from rest_framework.exceptions import Throttled, ValidationError
from rest_framework_simplejwt.exceptions import TokenError

from core.identificadores import extraer_codigo

from .correos import enviar_codigo_recuperacion
from .excepciones import (
    CodigoInvalido,
    CredencialesInvalidas,
    CuentaInactiva,
    RestablecimientoInvalido,
    SesionInvalida,
)
from .models import Administrador, CodigoRecuperacion
from .tokens import TokenPikaFit, emitir_tokens

# Recuperación de contraseña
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


def _generar_codigo_numerico():
    """6 dígitos aleatorios criptográficamente seguros; puede empezar en 0."""
    return "".join(secrets.choice("0123456789") for _ in range(DIGITOS_CODIGO))


def _vigencia_segundos():
    return settings.PASSWORD_RESET_TIMEOUT


# Sesión
def iniciar_sesion(correo, contrasena):
    administrador = Administrador.objects.filter(correo=_normalizar(correo)).first()
    if administrador is None:
        make_password(contrasena)  # mismo tiempo de respuesta exista o no el correo
        raise CredencialesInvalidas()
    if not administrador.check_password(contrasena):
        raise CredencialesInvalidas()
    if not administrador.activo:  # solo se informa si la contraseña es correcta
        raise CuentaInactiva()
    administrador.last_login = timezone.now()
    administrador.save(update_fields=["last_login"])
    return {**emitir_tokens(administrador), "usuario": administrador}


def renovar_sesion(token_renovacion):
    try:
        refresh = TokenPikaFit(token_renovacion)  # valida firma, vencimiento y tipo "refresh"
    except TokenError:
        raise SesionInvalida()
    administrador = _buscar_por_codigo(refresh.get("user_id"))
    if administrador is None or not administrador.activo or refresh.get("ver") != administrador.version_sesion:
        raise SesionInvalida()
    return emitir_tokens(administrador)["token_acceso"]  # con el rol actualizado


def cerrar_sesion(administrador):
    administrador.version_sesion += 1
    administrador.save(update_fields=["version_sesion"])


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
    return {"vigencia_segundos": _vigencia_segundos(), "reenvio_segundos": REENVIO_SEGUNDOS}


# Recuperación de contraseña, paso 2: verificar el código
def verificar_codigo(correo, codigo):
    """Si el código es correcto lo consume y entrega una autorización firmada para cambiar la contraseña."""
    correo = _normalizar(correo)
    registro = CodigoRecuperacion.objects.filter(correo=correo).first()

    if registro is None or not registro.codigo_hash or registro.fecha_expiracion <= timezone.now():
        make_password(codigo)  # mismo tiempo de respuesta que una verificación real
        raise CodigoInvalido()

    if not check_password(codigo, registro.codigo_hash):
        registro.intentos += 1
        if registro.intentos >= INTENTOS_MAXIMOS:
            registro.delete()
        else:
            registro.save(update_fields=["intentos"])
        raise CodigoInvalido()

    registro.delete()  # un solo uso
    administrador = Administrador.objects.filter(correo=correo, activo=True).first()
    if administrador is None:  # la cuenta se desactivó después de pedir el código
        raise CodigoInvalido()

    autorizacion = {"cuenta": administrador.codigo, "token": default_token_generator.make_token(administrador)}
    return {
        "token_restablecimiento": signing.dumps(autorizacion, salt=SAL_RESTABLECIMIENTO),
        "expira_en_segundos": _vigencia_segundos(),
    }


# Recuperación de contraseña, paso 3: definir la nueva contraseña
def restablecer_contrasena(token_restablecimiento, nueva_contrasena):
    try:
        autorizacion = signing.loads(token_restablecimiento, salt=SAL_RESTABLECIMIENTO, max_age=_vigencia_segundos())
    except signing.BadSignature:  # alterado o vencido (SignatureExpired hereda de BadSignature)
        raise RestablecimientoInvalido()

    administrador = _buscar_por_codigo(autorizacion.get("cuenta"))
    # check_token falla si la contraseña ya cambió con esta autorización (un solo uso)
    if (administrador is None or not administrador.activo
            or not default_token_generator.check_token(administrador, autorizacion.get("token", ""))):
        raise RestablecimientoInvalido()

    try:
        validate_password(nueva_contrasena, user=administrador)
    except DjangoValidationError as error:
        raise ValidationError({"nueva_contrasena": error.messages})
    administrador.set_password(nueva_contrasena)
    administrador.version_sesion += 1  # cierra las sesiones abiertas con la contraseña anterior
    administrador.save(update_fields=["password", "version_sesion"])