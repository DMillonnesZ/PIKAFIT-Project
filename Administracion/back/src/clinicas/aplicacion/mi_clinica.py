"""
La clínica del personal que inició sesión. Todo el personal de la clínica la ve; el administrador de la clínica
cambia solo lo de su día a día: teléfono, correo, horario y la guía del chequeo. El nombre, el RUC, la ubicación,
la foto y activarla o desactivarla siguen con la administración general del gimnasio.
"""
from typing import Any

from core.excepciones import RecursoNoEncontrado
from core.identificadores import extraer_codigo
from cuenta.dominio.roles import Rol
from cuenta.persistencia.models import Administrador
from personal.aplicacion import services as personal

from clinicas.aplicacion import services
from clinicas.persistencia.models import Clinica

EDITABLES = ("telefono", "correo", "horario", "requisitos")


def obtener(cuenta) -> Clinica:
    clinica = Clinica.objects.filter(pk=cuenta.clinica_id, eliminada=False).first()
    if clinica is None:
        raise RecursoNoEncontrado("Tu clínica ya no está disponible. Comunícate con el gimnasio.")
    return clinica


def editar(cuenta, datos: dict[str, Any]) -> Clinica:
    """Mismas validaciones y bitácora que la edición del gimnasio, solo con los campos permitidos."""
    clinica = obtener(cuenta)
    return services.editar(clinica.identificador, {campo: datos[campo] for campo in EDITABLES if campo in datos},
                           cuenta)


# Recepcionistas de la clínica (el administrador de la clínica los crea y los quita)
def recepcionistas(cuenta) -> list[Administrador]:
    return list(Administrador.objects.filter(clinica_id=cuenta.clinica_id, rol=Rol.RECEPCIONISTA_CLINICA,
                                             eliminado=False).order_by("apellidos", "nombres"))


def _recepcionista(cuenta, identificador) -> Administrador:
    """El recepcionista debe ser de la misma clínica; si no, se responde como si no existiera."""
    codigo = extraer_codigo(identificador)
    encontrado = None
    if codigo:
        encontrado = Administrador.objects.filter(codigo=codigo, clinica_id=cuenta.clinica_id,
                                                  rol=Rol.RECEPCIONISTA_CLINICA, eliminado=False).first()
    if encontrado is None:
        raise RecursoNoEncontrado("El recepcionista no existe.")
    return encontrado


def crear_recepcionista(cuenta, datos: dict[str, Any]) -> Administrador:
    """Alta con el mismo flujo del personal: queda pendiente y le llega su código de activación por correo."""
    clinica = obtener(cuenta)
    return personal.crear({**datos, "rol": Rol.RECEPCIONISTA_CLINICA, "clinica": clinica.identificador}, cuenta)


def editar_recepcionista(cuenta, identificador, datos: dict[str, Any]) -> Administrador:
    """Solo sus datos personales: el rol y la clínica no cambian desde aquí."""
    recepcionista = _recepcionista(cuenta, identificador)
    cambios = {campo: datos[campo] for campo in ("nombres", "apellidos", "dni") if campo in datos}
    return personal.editar(recepcionista.identificador, cambios, cuenta)


def cambiar_estado_recepcionista(cuenta, identificador, activo: bool) -> Administrador:
    recepcionista = _recepcionista(cuenta, identificador)
    return personal.cambiar_estado(recepcionista.identificador, activo, cuenta)


def eliminar_recepcionista(cuenta, identificador) -> None:
    personal.eliminar(_recepcionista(cuenta, identificador).identificador, cuenta)


def reenviar_codigo_recepcionista(cuenta, identificador) -> dict[str, int]:
    return personal.reenviar_activacion(_recepcionista(cuenta, identificador).identificador, cuenta)
