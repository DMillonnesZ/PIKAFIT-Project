"""
Números de Planes: las tarjetas de la pantalla y el resumen de cada plan (HU-057).

Una suscripción es una membresía vendida (alta o renovación). Todo se calcula aquí; el front solo lo muestra.
sede_id None = todas las sedes (administración general); si no, solo esa sede (administrador de sede).
"""
import math
from datetime import date, timedelta
from typing import Any

from sedes.persistencia.models import Sede
from socios.dominio import fechas, renovaciones
from socios.persistencia.consultas import historial_de
from socios.persistencia.models import Membresia, Socio, TipoMembresia

from planes.dominio import textos
from planes.persistencia.models import Plan

DIAS_RENDIMIENTO = 30
DIAS_TASA = 30
CANTIDAD_ULTIMAS = 4
POR_PAGINA = 10
TEXTOS_ESTADO = {"vigente": "Activa", "vencida": "Vencida", "por_iniciar": "Por iniciar"}


# Utilidades internas
def variacion(actual, anterior) -> int | None:
    """% frente al periodo anterior; None si el anterior fue 0 (no hay con qué comparar)."""
    if not anterior:
        return None
    return round((actual - anterior) * 100 / anterior)


def _membresias(sede_id, plan=None):
    membresias = Membresia.objects.all() if sede_id is None else Membresia.objects.filter(sede_id=sede_id)
    return membresias if plan is None else membresias.filter(plan_id=plan.pk)


def _socios(sede_id):
    return Socio.objects.all() if sede_id is None else Socio.objects.filter(sede_id=sede_id)


def _meses(hoy: date) -> tuple[date, date, date]:
    """Inicio del mes anterior, inicio de este mes e inicio del siguiente."""
    return fechas.inicio_de_mes(hoy, 1), fechas.inicio_de_mes(hoy), fechas.inicio_de_mes(hoy, -1)


def _por_mes(dias: list[date], hoy: date) -> tuple[int, int]:
    """Cuántos días de la lista caen en este mes (hasta hoy) y cuántos en el anterior."""
    anterior, actual, _ = _meses(hoy)
    return (sum(1 for dia in dias if actual <= dia <= hoy), sum(1 for dia in dias if anterior <= dia < actual))


def _numero(dias: list[date], hoy: date) -> dict[str, Any]:
    este_mes, mes_anterior = _por_mes(dias, hoy)
    return {"total": este_mes, "variacion": variacion(este_mes, mes_anterior)}


def _activas_al(dia: date, membresias, inactivos: set) -> int:
    """Socios con una membresía (de la lista) que cubre ese día, sin las cuentas desactivadas."""
    return len({
        membresia.socio_id for membresia in membresias
        if membresia.fecha_inicio <= dia <= membresia.fecha_fin and membresia.socio_id not in inactivos
    })


def _tasa(vencimientos, desde: date, hasta: date) -> int | None:
    """% de las membresías vencidas en [desde, hasta] que se renovaron (None si no venció ninguna)."""
    del_tramo = [vencimiento for vencimiento in vencimientos if desde <= vencimiento.dia <= hasta]
    if not del_tramo:
        return None
    return round(sum(1 for vencimiento in del_tramo if vencimiento.renovada) * 100 / len(del_tramo))


# Tarjetas de la pantalla
def resumen(sede_id) -> dict[str, Any]:
    """Total de planes, suscripciones activas, nuevas del mes, tasa de renovación y los tipos para el filtro."""
    hoy = fechas.hoy()
    _, inicio_mes, _ = _meses(hoy)
    planes = list(Plan.objects.filter(eliminado=False))
    membresias = list(_membresias(sede_id).only("socio_id", "fecha_inicio", "fecha_fin", "fecha_registro", "tipo"))
    inactivos = set(_socios(sede_id).filter(activo=False).values_list("id", flat=True))

    activas = _socios(sede_id).filter(activo=True, fecha_inicio__lte=hoy, fecha_fin__gte=hoy).count()
    activas_antes = _activas_al(inicio_mes - timedelta(days=1), membresias, inactivos)
    altas = [fechas.fecha_local(m.fecha_registro) for m in membresias if m.tipo == TipoMembresia.ALTA]

    vencimientos = renovaciones.vencimientos(membresias, hoy)
    tasa = _tasa(vencimientos, hoy - timedelta(days=DIAS_TASA), hoy)
    tasa_antes = _tasa(vencimientos, hoy - timedelta(days=DIAS_TASA * 2), hoy - timedelta(days=DIAS_TASA + 1))

    presentes = {plan.tipo for plan in planes}
    return {
        "total_planes": len(planes),
        "planes_activos": sum(1 for plan in planes if plan.activo),
        "suscripciones_activas": {"total": activas, "variacion": variacion(activas, activas_antes)},
        "nuevas_mes": _numero(altas, hoy),
        # Puntos porcentuales frente a los 30 días anteriores
        "tasa_renovacion": {
            "porcentaje": tasa,
            "variacion_pp": tasa - tasa_antes if tasa is not None and tasa_antes is not None else None,
        },
        "tipos": [{"valor": codigo, "texto": texto} for codigo, texto in textos.TIPOS if (codigo, texto) in presentes],
    }


# Resumen de un plan
def del_plan(plan: Plan, sede_id) -> dict[str, Any]:
    """Suscripciones activas, nuevas, renovaciones y vencidas sin renovar del mes, y el rendimiento de 30 días."""
    hoy = fechas.hoy()
    _, inicio_mes, _ = _meses(hoy)
    campos = ("socio_id", "fecha_inicio", "fecha_fin", "fecha_registro", "tipo")
    membresias = list(_membresias(sede_id, plan).only(*campos))
    inactivos = set(_socios(sede_id).filter(activo=False).values_list("id", flat=True))

    activas = _socios(sede_id).filter(plan_id=plan.pk, activo=True, fecha_inicio__lte=hoy, fecha_fin__gte=hoy).count()
    activas_antes = _activas_al(inicio_mes - timedelta(days=1), membresias, inactivos)
    nuevas = [fechas.fecha_local(m.fecha_registro) for m in membresias if m.tipo == TipoMembresia.ALTA]
    renovadas = [fechas.fecha_local(m.fecha_registro) for m in membresias if m.tipo == TipoMembresia.RENOVACION]
    vencidas = [
        vencimiento.dia
        for vencimiento in renovaciones.vencimientos(membresias, hoy, historial_de(membresias))
        if not vencimiento.renovada
    ]

    dias = [hoy - timedelta(days=atras) for atras in range(DIAS_RENDIMIENTO - 1, -1, -1)]
    serie = {
        "nuevas": [nuevas.count(dia) for dia in dias],
        "renovaciones": [renovadas.count(dia) for dia in dias],
        "vencidas": [vencidas.count(dia) for dia in dias],
    }
    return {
        "suscripciones_activas": {"total": activas, "variacion": variacion(activas, activas_antes)},
        "nuevas_mes": _numero(nuevas, hoy),
        "renovaciones_mes": _numero(renovadas, hoy),
        "vencidas_mes": _numero(vencidas, hoy),
        "rendimiento": {
            "etiquetas": [f"{dia:%d/%m}" for dia in dias],
            **serie,
            "totales": {clave: sum(valores) for clave, valores in serie.items()},
        },
    }


# Suscripciones del plan
def _filas(membresias, hoy: date) -> list[dict[str, Any]]:
    """Cada membresía con su socio, su sede y su estado (según sus propias fechas)."""
    membresias = list(membresias)
    if not membresias:
        return []
    socios = {s.pk: s for s in Socio.objects.filter(pk__in=list({m.socio_id for m in membresias}))}
    sedes = {s.pk: s.nombre for s in Sede.objects.filter(pk__in=list({m.sede_id for m in membresias}))}
    filas = []
    for membresia in membresias:
        socio = socios.get(membresia.socio_id)
        if membresia.fecha_inicio > hoy:
            estado = "por_iniciar"
        elif membresia.fecha_fin < hoy:
            estado = "vencida"
        else:
            estado = "vigente"
        filas.append({
            "fecha_registro": membresia.fecha_registro,
            "socio": {
                "identificador": socio.identificador if socio else None,
                "nombre": socio.nombre_completo if socio else "Socio no disponible",
            },
            "sede": sedes.get(membresia.sede_id, "—"),
            "fecha_inicio": membresia.fecha_inicio,
            "fecha_fin": membresia.fecha_fin,
            "tipo": membresia.tipo,
            "tipo_texto": membresia.get_tipo_display(),
            "precio_texto": membresia.precio_texto,
            "estado": estado,
            "estado_texto": TEXTOS_ESTADO[estado],
        })
    return filas


def ultimas(plan: Plan, sede_id) -> list[dict[str, Any]]:
    recientes = _membresias(sede_id, plan).order_by("-fecha_registro")[:CANTIDAD_ULTIMAS]
    return _filas(recientes, fechas.hoy())


def suscripciones(plan: Plan, sede_id, pagina: int) -> dict[str, Any]:
    """Página de membresías del plan, de la más reciente a la más antigua."""
    membresias = _membresias(sede_id, plan)
    total = membresias.count()
    paginas = max(1, math.ceil(total / POR_PAGINA))
    pagina = min(pagina, paginas)
    inicio = (pagina - 1) * POR_PAGINA
    filas = _filas(membresias.order_by("-fecha_registro")[inicio: inicio + POR_PAGINA], fechas.hoy())
    return {"resultados": filas, "total": total, "pagina": pagina, "paginas": paginas, "por_pagina": POR_PAGINA,
            "desde": inicio + 1 if total else 0, "hasta": inicio + len(filas)}
