"""Consultas de socios que comparten otras apps."""
from socios.persistencia.models import Membresia


def historial_de(membresias) -> list[Membresia]:
    """Todas las membresías de los socios de la lista (para revisar las renovaciones en cualquier plan)."""
    socios = {membresia.socio_id for membresia in membresias}
    if not socios:
        return []
    return list(Membresia.objects.filter(socio_id__in=list(socios)).only("socio_id", "fecha_inicio", "fecha_fin"))
