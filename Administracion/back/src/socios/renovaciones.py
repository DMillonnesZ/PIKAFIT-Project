"""
Cuándo venció cada membresía y si el socio la renovó a tiempo. Lo usan las estadísticas de Socios, Inicio y Planes.

Una membresía vence el día siguiente a su fin; cuenta como renovada si otra del mismo socio (de cualquier plan)
empieza a más tardar DIAS_GRACIA días después y termina más tarde: volver a los pocos días también es renovar.
"""
from collections import defaultdict
from datetime import date, timedelta
from typing import NamedTuple

from .models import Membresia

DIAS_GRACIA = 7

class Vencimiento(NamedTuple):
    membresia: Membresia
    dia: date  # día en que quedó vencida (el siguiente a su fin)
    renovada: bool


def vencimientos(membresias, hoy: date, historial=None) -> list[Vencimiento]:
    """
    Las membresías ya vencidas (hasta hoy) de la lista. historial: todas las membresías de esos socios, para ver si
    alguna la continúa (por defecto, la misma lista).
    """
    membresias = list(membresias)
    por_socio = defaultdict(list)
    for otra in (membresias if historial is None else historial):
        por_socio[otra.socio_id].append(otra)
    resultado = []
    for membresia in membresias:
        dia = membresia.fecha_fin + timedelta(days=1)
        if dia > hoy:
            continue
        renovada = any(
            otra.pk != membresia.pk
            and otra.fecha_inicio <= dia + timedelta(days=DIAS_GRACIA)
            and otra.fecha_fin > membresia.fecha_fin
            for otra in por_socio[membresia.socio_id]
        )
        resultado.append(Vencimiento(membresia, dia, renovada))
    return resultado


def historial_de(membresias) -> list[Membresia]:
    """Todas las membresías de los socios de la lista (para revisar las renovaciones en cualquier plan)."""
    socios = {membresia.socio_id for membresia in membresias}
    if not socios:
        return []
    return list(Membresia.objects.filter(socio_id__in=list(socios)).only("socio_id", "fecha_inicio", "fecha_fin"))
