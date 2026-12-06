"""Registro en la bitácora de auditoría. Otros módulos llaman a registrar(); no hay funciones para editar ni borrar."""
from core.solicitudes import SIN_SOLICITUD, id_actual

from bitacora.persistencia.models import RegistroBitacora


def registrar(tipo, cuenta, afectado, valor_anterior, valor_nuevo) -> RegistroBitacora:
    """Guarda un evento con quién lo hizo, qué afectó y los valores anterior y nuevo (CA-008.1)."""
    id_solicitud = id_actual()
    registro = RegistroBitacora(
        tipo=tipo,
        realizado_por=cuenta.codigo,
        realizado_por_nombre=cuenta.nombre_completo,
        afectado=afectado,
        valor_anterior="" if valor_anterior is None else str(valor_anterior),
        valor_nuevo=str(valor_nuevo),
        id_solicitud="" if id_solicitud == SIN_SOLICITUD else id_solicitud,
    )
    registro.save()
    return registro
