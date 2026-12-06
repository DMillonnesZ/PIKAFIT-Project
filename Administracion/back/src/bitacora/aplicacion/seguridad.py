"""
Eventos de seguridad del panel (colección eventos_seguridad): bloqueos temporales de un correo y límites de
solicitudes por IP superados. Sirven para detectar ataques de fuerza bruta sin guardar datos sensibles.

Registrar es lo de menos frente a responder: si la base falla, se deja en el log y la petición sigue igual.
"""
import logging

from django.db import DatabaseError
from pymongo.errors import PyMongoError

from bitacora.persistencia.models import EventoSeguridad, OrigenEvento
from core.solicitudes import SIN_SOLICITUD, id_actual

registro = logging.getLogger("cuenta.seguridad")


def registrar_evento(tipo, ip, correo="", zona=""):
    """correo ya enmascarado (ad***@pikafit.pe) o vacío; zona solo para los límites por IP."""
    id_solicitud = id_actual()
    try:
        EventoSeguridad.objects.create(
            origen=OrigenEvento.PANEL,
            tipo=tipo,
            ip=ip,
            correo=correo,
            zona=zona,
            id_solicitud="" if id_solicitud == SIN_SOLICITUD else id_solicitud,
        )
    except (DatabaseError, PyMongoError) as error:
        registro.error("No se pudo guardar el evento de seguridad %s (IP %s): %s", tipo, ip, error)
