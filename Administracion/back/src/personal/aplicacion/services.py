"""
Gestión del personal del gimnasio y de las clínicas (HU-005 asignación de roles y HU-007 alta del personal).

No conoce HTTP: recibe datos validados y lanza excepciones de dominio. Eliminar una cuenta la quita de la lista y le
impide entrar, pero el documento nunca se borra: su historial (bitácora, pases validados) se conserva. Cada cambio
queda en la bitácora.

Nadie puede cambiar su propio rol ni desactivarse: como quien hace estos cambios es un administrador del gimnasio
activo, siempre queda al menos uno.
"""
import logging
from typing import Any

from django.utils import timezone
from rest_framework.exceptions import ValidationError

from bitacora.aplicacion import services as bitacora
from bitacora.persistencia.models import TipoEvento
from core.excepciones import RecursoNoEncontrado
from core.identificadores import extraer_codigo
from cuenta.aplicacion import services as cuenta_services
from cuenta.persistencia.models import Administrador, CodigoRecuperacion, IntentoInicioSesion
from cuenta.dominio.roles import ROLES_CLINICA, Rol
from sedes.persistencia.models import Sede

from clinicas.aplicacion import services as clinicas
from clinicas.persistencia.models import Clinica
from sedes.aplicacion import services as sedes

from personal.dominio.excepciones import DatoDuplicado, OperacionNoPermitida

registro = logging.getLogger("personal")

MENSAJE_SIN_CLINICAS = "Aún no hay clínicas registradas. Primero registra la clínica en el módulo Clínicas."
CAMPOS_DATOS = ("nombres", "apellidos", "dni")
LARGO_VALOR_BITACORA = 200
# Dominio reservado (RFC 2606): nunca recibe correos. Reemplaza el correo de una cuenta eliminada para liberarlo.
DOMINIO_ELIMINADAS = "cuenta-eliminada.invalid"


# Utilidades internas
def _obtener(identificador) -> Administrador:
    """Cuenta por su identificador público (slug-código o solo el código); si no existe, 404."""
    codigo = extraer_codigo(identificador)
    cuenta = Administrador.objects.filter(codigo=codigo, eliminado=False).first() if codigo else None
    if cuenta is None:
        raise RecursoNoEncontrado("La cuenta del personal no existe.")
    return cuenta


def _validar_unicos(correo=None, dni=None, excluir=None):
    """El correo y el DNI no pueden repetirse entre las cuentas del personal (CA de la HU-007)."""
    cuentas = Administrador.objects.all()
    if excluir is not None:
        cuentas = cuentas.exclude(pk=excluir.pk)
    if correo and cuentas.filter(correo=correo).exists():
        raise DatoDuplicado("correo", "Este correo ya está registrado.")
    if dni and cuentas.filter(dni=dni).exists():
        raise DatoDuplicado("dni", "Este DNI ya está registrado.")


def _resolver_clinica(rol, identificador_clinica):
    """
    Clínica del personal de clínica: obligatoria, activa y vigente. Los administradores del gimnasio no tienen clínica.
    """
    if rol not in ROLES_CLINICA:
        if identificador_clinica:
            raise ValidationError({"clinica": ["Solo el personal de clínica tiene clínica."]})
        return None
    if not identificador_clinica:
        mensaje = "Elige la clínica." if clinicas.hay_clinicas_activas() else MENSAJE_SIN_CLINICAS
        raise ValidationError({"clinica": [mensaje]})
    return clinicas.clinica_asignable(identificador_clinica)


def _nombre_clinica(clinica_id):
    clinica = Clinica.objects.filter(pk=clinica_id).first() if clinica_id else None
    return clinica.nombre if clinica else ""


def _resolver_sede(rol, identificador_sede):
    """
    Sede (alcance) de un administrador del gimnasio. Obligatoria cuando ya hay sedes activas; mientras no existan,
    la cuenta queda sin sede (acceso total). El personal de clínica no tiene sede.
    """
    if rol != Rol.ADMINISTRADOR_GIMNASIO:
        if identificador_sede:
            raise ValidationError({"sede": ["Solo los administradores del gimnasio tienen sede."]})
        return None
    if not identificador_sede:
        if sedes.hay_sedes_activas():
            raise ValidationError({"sede": ["Elige la sede de este administrador."]})
        return None
    return sedes.sede_asignable(identificador_sede)


def _nombre_sede(sede_id):
    if sede_id is None:
        return "Sin sede (acceso total)"
    sede = Sede.objects.filter(pk=sede_id).first()
    return sede.nombre if sede else "Sede eliminada"


def _no_sobre_si_mismo(cuenta, realizado_por, mensaje):
    if cuenta.pk == realizado_por.pk:
        raise OperacionNoPermitida(mensaje)


def _recortar(texto):
    return texto if len(texto) <= LARGO_VALOR_BITACORA else texto[: LARGO_VALOR_BITACORA - 1] + "…"


# Consulta
def referencias() -> dict[str, dict]:
    """Sedes y clínicas por id, para mostrar el nombre de la sede o clínica de cada cuenta (una consulta cada una)."""
    return {
        "sedes": {sede.pk: sede for sede in Sede.objects.filter(eliminada=False)},
        "clinicas": {clinica.pk: clinica for clinica in Clinica.objects.all()},
    }


def listar() -> list[Administrador]:
    """Todo el personal (activo, pendiente e inactivo) salvo el eliminado, ordenado por apellidos y nombres."""
    return list(Administrador.objects.filter(eliminado=False).order_by("apellidos", "nombres"))


# Alta (HU-007)
def crear(datos: dict[str, Any], realizado_por) -> Administrador:
    """
    Registra una cuenta sin contraseña y le envía el código de activación por correo.
    La persona define su contraseña con ese código (mismo flujo que la recuperación).
    """
    correo = datos["correo"].strip().lower()
    _validar_unicos(correo=correo, dni=datos["dni"])
    clinica = _resolver_clinica(datos["rol"], datos.get("clinica"))
    sede = _resolver_sede(datos["rol"], datos.get("sede"))

    cuenta = Administrador.objects.create_user(
        correo=correo,
        password=None,  # contraseña inutilizable: la cuenta queda pendiente de activación
        nombres=datos["nombres"],
        apellidos=datos["apellidos"],
        dni=datos["dni"],
        rol=datos["rol"],
        clinica_id=clinica.pk if clinica else None,
        sede_id=sede.pk if sede else None,
    )
    try:
        bitacora.registrar(TipoEvento.ALTA_PERSONAL, realizado_por, cuenta.codigo, "", cuenta.rol)
    except Exception:
        # Sin transacciones en MongoDB: si la bitácora falla no queda una cuenta creada sin registro (RNF-10)
        Administrador.objects.filter(pk=cuenta.pk).delete()
        registro.exception("No se pudo registrar en la bitácora el alta de %s; se deshizo", cuenta.codigo)
        raise
    cuenta_services.enviar_codigo_activacion_cuenta(cuenta)
    registro.info("Alta de personal %s como %s (por %s)", cuenta.codigo, cuenta.rol, realizado_por.codigo)
    return cuenta


# Edición: datos y rol (HU-005)
def editar(identificador, datos: dict[str, Any], realizado_por) -> Administrador:
    """
    Cambia nombres, apellidos, DNI, rol, clínica o sede. El correo no se edita: es con lo que se inicia sesión.
    El nuevo rol rige desde la siguiente petición de esa persona: los permisos leen el rol de la base, no del token.
    """
    cuenta = _obtener(identificador)
    anteriores = {campo: getattr(cuenta, campo) for campo in (*CAMPOS_DATOS, "rol", "clinica_id", "sede_id")}

    nuevo_rol = datos.get("rol", cuenta.rol)
    cambia_rol = nuevo_rol != cuenta.rol
    if cambia_rol:
        _no_sobre_si_mismo(cuenta, realizado_por, "No puedes cambiar tu propio rol.")
    # Clínica: se resuelve si la envían; al pasar a un rol de clínica sin indicarla, se usa la que tenía (si tenía)
    if nuevo_rol in ROLES_CLINICA:
        if "clinica" in datos or cuenta.clinica_id is None:
            nueva_clinica_id = _resolver_clinica(nuevo_rol, datos.get("clinica")).pk
        else:
            nueva_clinica_id = cuenta.clinica_id
    else:
        _resolver_clinica(nuevo_rol, datos.get("clinica"))  # rechaza una clínica para el gimnasio
        nueva_clinica_id = None
    cambia_clinica = nueva_clinica_id != cuenta.clinica_id
    if datos.get("dni") and datos["dni"] != cuenta.dni:
        _validar_unicos(dni=datos["dni"], excluir=cuenta)
    # Sede: se resuelve si la envían o si cambia el rol (al pasar a clínica se quita)
    nueva_sede_id = cuenta.sede_id
    if "sede" in datos or cambia_rol:
        identificador_sede = datos.get("sede") if "sede" in datos else None
        if nuevo_rol == Rol.ADMINISTRADOR_GIMNASIO and "sede" not in datos:
            nueva_sede_id = cuenta.sede_id  # sigue con la que tenía
        else:
            sede = _resolver_sede(nuevo_rol, identificador_sede)
            nueva_sede_id = sede.pk if sede else None
    cambia_sede = nueva_sede_id != cuenta.sede_id
    if cambia_sede:
        _no_sobre_si_mismo(cuenta, realizado_por, "No puedes cambiar tu propia sede.")

    for campo in CAMPOS_DATOS:
        if campo in datos:
            setattr(cuenta, campo, datos[campo])
    cuenta.rol = nuevo_rol
    cuenta.clinica_id = nueva_clinica_id
    cuenta.sede_id = nueva_sede_id

    datos_cambiados = [campo for campo in CAMPOS_DATOS if getattr(cuenta, campo) != anteriores[campo]]
    if not cambia_rol and not cambia_sede and not cambia_clinica and not datos_cambiados:
        return cuenta  # nada que guardar ni registrar

    cuenta.full_clean(exclude=["password"])
    cuenta.save()
    try:
        if cambia_rol:
            bitacora.registrar(TipoEvento.CAMBIO_ROL, realizado_por, cuenta.codigo, anteriores["rol"], cuenta.rol)
        if cambia_clinica and cuenta.clinica_id is not None:
            bitacora.registrar(TipoEvento.ASIGNACION_CLINICA, realizado_por, cuenta.codigo,
                               _nombre_clinica(anteriores["clinica_id"]), _nombre_clinica(cuenta.clinica_id))
        if cambia_sede:
            bitacora.registrar(TipoEvento.ASIGNACION_SEDE, realizado_por, cuenta.codigo,
                               _nombre_sede(anteriores["sede_id"]), _nombre_sede(cuenta.sede_id))
        if datos_cambiados:
            antes = "; ".join(f"{campo}: {anteriores[campo]}" for campo in datos_cambiados)
            despues = "; ".join(f"{campo}: {getattr(cuenta, campo)}" for campo in datos_cambiados)
            bitacora.registrar(TipoEvento.CAMBIO_DATOS_PERSONAL, realizado_por, cuenta.codigo,
                               _recortar(antes), _recortar(despues))
    except Exception:
        Administrador.objects.filter(pk=cuenta.pk).update(**anteriores)
        registro.exception("No se pudo registrar en la bitácora el cambio de %s; se devolvieron sus datos", cuenta.codigo)
        raise
    registro.info("Personal %s actualizado (por %s)", cuenta.codigo, realizado_por.codigo)
    return cuenta


# Activar y desactivar
def cambiar_estado(identificador, activo: bool, realizado_por) -> Administrador:
    """
    Desactivar impide iniciar sesión y cierra las sesiones abiertas; el historial se conserva.
    Reactivar devuelve el acceso con la misma contraseña (o deja la cuenta pendiente si nunca se activó).
    """
    cuenta = _obtener(identificador)
    if cuenta.activo == activo:
        return cuenta
    if not activo:
        _no_sobre_si_mismo(cuenta, realizado_por, "No puedes desactivar tu propia cuenta.")

    cuenta.activo = activo
    campos = ["activo"]
    if not activo:
        cuenta.version_sesion += 1  # invalida los tokens ya emitidos
        campos.append("version_sesion")
    cuenta.save(update_fields=campos)
    try:
        tipo = TipoEvento.REACTIVACION_CUENTA if activo else TipoEvento.DESACTIVACION_CUENTA
        anterior, nuevo = ("inactivo", "activo") if activo else ("activo", "inactivo")
        bitacora.registrar(tipo, realizado_por, cuenta.codigo, anterior, nuevo)
    except Exception:
        Administrador.objects.filter(pk=cuenta.pk).update(activo=not activo)
        registro.exception("No se pudo registrar en la bitácora el cambio de estado de %s; se deshizo", cuenta.codigo)
        raise
    if not activo:
        CodigoRecuperacion.objects.filter(correo=cuenta.correo).delete()  # un código pendiente ya no sirve
    registro.info("Personal %s %s (por %s)", cuenta.codigo, "reactivado" if activo else "desactivado",
                  realizado_por.codigo)
    return cuenta


# Eliminar (la cuenta sale de la lista; el documento y su historial se conservan)
def eliminar(identificador, realizado_por) -> None:
    """
    Para corregir un registro equivocado (por ejemplo, un correo mal escrito) o dar de baja a alguien.
    La cuenta deja de listarse, no puede iniciar sesión y se cierran sus sesiones. Su correo y su DNI quedan libres
    para registrarla otra vez; los originales quedan en la bitácora junto con quién y cuándo la eliminó.
    """
    cuenta = _obtener(identificador)
    _no_sobre_si_mismo(cuenta, realizado_por, "No puedes eliminar tu propia cuenta.")
    anteriores = {campo: getattr(cuenta, campo) for campo in ("correo", "dni", "activo", "version_sesion")}

    cuenta.eliminado = True
    cuenta.fecha_eliminacion = timezone.now()
    cuenta.activo = False
    cuenta.version_sesion += 1  # invalida los tokens ya emitidos
    cuenta.correo = f"eliminado-{cuenta.codigo}@{DOMINIO_ELIMINADAS}"  # libera el correo (único) sin perder el documento
    cuenta.dni = ""
    cuenta.save(update_fields=["eliminado", "fecha_eliminacion", "activo", "version_sesion", "correo", "dni"])
    try:
        bitacora.registrar(TipoEvento.ELIMINACION_CUENTA, realizado_por, cuenta.codigo,
                           _recortar(f"correo: {anteriores['correo']}; dni: {anteriores['dni'] or '-'}"), "eliminada")
    except Exception:
        Administrador.objects.filter(pk=cuenta.pk).update(eliminado=False, fecha_eliminacion=None, **anteriores)
        registro.exception("No se pudo registrar en la bitácora la eliminación de %s; se deshizo", cuenta.codigo)
        raise
    # Un código de activación o recuperación pendiente ya no sirve, y los intentos fallidos se olvidan
    CodigoRecuperacion.objects.filter(correo=anteriores["correo"]).delete()
    IntentoInicioSesion.objects.filter(correo=anteriores["correo"]).delete()
    registro.info("Personal %s eliminado de la lista (por %s)", cuenta.codigo, realizado_por.codigo)


# Reenvío del código de activación
def reenviar_activacion(identificador, realizado_por) -> dict[str, int]:
    """Nuevo código para una cuenta activa que aún no se activó (por ejemplo, porque el anterior venció)."""
    cuenta = _obtener(identificador)
    if not cuenta.activo:
        raise OperacionNoPermitida("La cuenta está desactivada. Reactívala antes de reenviar el código.")
    if not cuenta.pendiente_activacion:
        raise OperacionNoPermitida("Esta cuenta ya está activada.")
    tiempos = cuenta_services.enviar_codigo_activacion_cuenta(cuenta)
    bitacora.registrar(TipoEvento.REENVIO_ACTIVACION, realizado_por, cuenta.codigo, "", "código enviado")
    return tiempos
