"""
Números de socios y membresías: las tarjetas de Socios y los bloques de Inicio (HU-057).

Todo se calcula aquí; el front solo los muestra. sede_id None = todas las sedes (gerencia general); si no, solo
esa sede (jefe de sede). Las variaciones son el % frente al mes anterior (None si el mes anterior fue 0).
"""
from collections import defaultdict
from datetime import date, timedelta
from decimal import Decimal
from typing import Any

from planes.dominio import textos

from socios.dominio import estados, fechas, renovaciones
from socios.persistencia.models import Membresia, Socio
from socios.aplicacion.services import dias_aviso

MESES_SERIE = 6
LIMITE_VENCIMIENTOS = 5
DOS_DECIMALES = Decimal("0.01")
# Socios con nombre en la tarjeta de nuevos: los primeros van en los círculos y el resto en la lista del "+N"
MUESTRA_PERSONAS = 8


# Utilidades internas
def _socios(sede_id):
    return Socio.objects.all() if sede_id is None else Socio.objects.filter(sede_id=sede_id)


def _membresias(sede_id):
    return Membresia.objects.all() if sede_id is None else Membresia.objects.filter(sede_id=sede_id)


def variacion(actual, anterior) -> int | None:
    if not anterior:
        return None
    return round((actual - anterior) * 100 / anterior)


def _meses(hoy: date, cantidad: int) -> list[tuple[date, date]]:
    """[(primer día, primer día del mes siguiente)] de los últimos meses, del más antiguo al actual."""
    return [
        (fechas.inicio_de_mes(hoy, atras), fechas.inicio_de_mes(hoy, atras - 1))
        for atras in range(cantidad - 1, -1, -1)
    ]


def _activos_en(dia: date, membresias, inactivos: set) -> int:
    """Socios con una membresía que cubre ese día (sin contar las cuentas desactivadas)."""
    return len({
        membresia.socio_id for membresia in membresias
        if membresia.fecha_inicio <= dia <= membresia.fecha_fin and membresia.socio_id not in inactivos
    })


def _activos_hoy(sede_id, hoy: date) -> int:
    return _socios(sede_id).filter(activo=True, fecha_inicio__lte=hoy, fecha_fin__gte=hoy).count()


def _serie_activos(sede_id, hoy: date) -> list[int]:
    """Socios activos al cierre de cada uno de los últimos meses (el actual, a hoy)."""
    membresias = list(_membresias(sede_id).only("socio_id", "fecha_inicio", "fecha_fin"))
    inactivos = set(_socios(sede_id).filter(activo=False).values_list("id", flat=True))
    return [
        _activos_en(min(fin - timedelta(days=1), hoy), membresias, inactivos) for _, fin in _meses(hoy, MESES_SERIE)
    ]


def _personas(socios) -> list[dict[str, str]]:
    """Los primeros socios de la consulta (ya ordenada), con su plan."""
    return [{"identificador": socio.identificador, "nombre": socio.nombre_completo, "detalle": socio.plan_nombre}
            for socio in socios[:MUESTRA_PERSONAS]]


# Tarjetas de Socios
def tarjetas(sede_id) -> dict[str, Any]:
    """
    Socios totales, nuevos este mes, activos e ingresos del mes, cada uno con su variación y su minigráfica. Los
    nuevos traen además quiénes son (los más recientes primero): sus círculos reemplazan a la minigráfica.
    """
    hoy = fechas.hoy()
    inicio_mes = fechas.inicio_del_dia(fechas.inicio_de_mes(hoy))
    meses = _meses(hoy, MESES_SERIE)
    altas = [fechas.fecha_local(momento) for momento in _socios(sede_id).values_list("fecha_creacion", flat=True)]
    serie_total = [sum(1 for alta in altas if alta < fin) for _, fin in meses]
    serie_nuevos = [sum(1 for alta in altas if inicio <= alta < fin) for inicio, fin in meses]

    ingresos_por_mes: dict[date, Decimal] = defaultdict(Decimal)
    desde = fechas.inicio_del_dia(meses[0][0])
    vendidas = _membresias(sede_id).filter(fecha_registro__gte=desde).values_list("precio", "fecha_registro")
    for precio, registro in vendidas:
        ingresos_por_mes[fechas.inicio_de_mes(fechas.fecha_local(registro))] += Decimal(str(precio))
    serie_ingresos = [ingresos_por_mes[inicio].quantize(DOS_DECIMALES) for inicio, _ in meses]

    total, activos = len(altas), _activos_hoy(sede_id, hoy)
    ingresos = serie_ingresos[-1]
    return {
        "socios_totales": {"total": total, "variacion": variacion(total, serie_total[-2]), "serie": serie_total},
        "nuevos_mes": {"total": serie_nuevos[-1], "variacion": variacion(serie_nuevos[-1], serie_nuevos[-2]),
                       "serie": serie_nuevos,
                       "personas": _personas(_socios(sede_id).filter(fecha_creacion__gte=inicio_mes)
                                             .order_by("-fecha_creacion"))},
        "activos": {"total": activos, "porcentaje": round(activos * 100 / total) if total else 0,
                    "serie": _serie_activos(sede_id, hoy)},
        "ingresos_mes": {"total": str(ingresos), "total_texto": textos.soles(ingresos),
                         "variacion": variacion(ingresos, serie_ingresos[-2]),
                         "serie": [float(monto) for monto in serie_ingresos]},
    }


# Bloques de Inicio
def _periodos(hoy: date) -> dict[str, list[tuple[date, date, str]]]:
    """Tramos de cada periodo de la gráfica: (desde, hasta sin incluir, etiqueta)."""
    dias = [(hoy - timedelta(days=atras), hoy - timedelta(days=atras - 1), f"{hoy - timedelta(days=atras):%d/%m}")
            for atras in range(29, -1, -1)]
    semanas = []
    for atras in range(12, -1, -1):
        hasta = hoy + timedelta(days=1) - timedelta(weeks=atras)
        semanas.append((hasta - timedelta(weeks=1), hasta, f"{hasta - timedelta(weeks=1):%d/%m}"))
    meses = [(inicio, fin, fechas.MESES_CORTOS[inicio.month - 1]) for inicio, fin in _meses(hoy, 12)]
    return {"30_dias": dias, "3_meses": semanas, "1_anio": meses}


def _evolucion(sede_id, hoy: date) -> dict[str, dict[str, list]]:
    """
    Membresías nuevas (registradas) y vencidas sin renovar por tramo (ver renovaciones.py).
    Una membresía cuenta como vencida el día siguiente a su fin si el socio no la renovó.
    """
    membresias = list(_membresias(sede_id).only("socio_id", "fecha_inicio", "fecha_fin", "fecha_registro"))
    registradas = [fechas.fecha_local(membresia.fecha_registro) for membresia in membresias]
    vencidas = [v.dia for v in renovaciones.vencimientos(membresias, hoy) if not v.renovada]

    resultado = {}
    for clave, tramos in _periodos(hoy).items():
        resultado[clave] = {
            "etiquetas": [etiqueta for _, _, etiqueta in tramos],
            "nuevas": [sum(1 for dia in registradas if desde <= dia < hasta) for desde, hasta, _ in tramos],
            "vencidas": [sum(1 for dia in vencidas if desde <= dia < hasta) for desde, hasta, _ in tramos],
        }
    return resultado


def panel(sede_id) -> dict[str, Any]:
    """Bloques de Inicio que salen de socios y membresías."""
    hoy = fechas.hoy()
    aviso = dias_aviso()
    numeros = tarjetas(sede_id)
    serie_activos = numeros["activos"]["serie"]
    socios = _socios(sede_id)
    proximos = socios.filter(estados.filtro(estados.Estado.POR_VENCER, hoy, aviso)).order_by("fecha_fin", "apellidos")
    return {
        "socios": numeros["socios_totales"],
        "membresias_activas": {
            "total": numeros["activos"]["total"],
            "variacion": variacion(numeros["activos"]["total"], serie_activos[-2]),
            "serie": serie_activos,
        },
        "evolucion_membresias": _evolucion(sede_id, hoy),
        "estado_membresias": {
            "activas": socios.filter(estados.filtro(estados.Estado.VIGENTE, hoy, aviso)).count(),
            "por_vencer": socios.filter(estados.filtro(estados.Estado.POR_VENCER, hoy, aviso)).count(),
            "vencidas": socios.filter(estados.filtro(estados.Estado.VENCIDA, hoy, aviso)).count(),
        },
        "proximos_vencimientos": [
            {"identificador": socio.identificador, "socio": socio.nombre_completo, "plan": socio.plan_nombre,
             "dias_restantes": (socio.fecha_fin - hoy).days}
            for socio in proximos[:LIMITE_VENCIMIENTOS]
        ],
    }
