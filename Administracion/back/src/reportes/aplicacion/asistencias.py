"""
Pestaña Asistencias de Reportes: cuántas veces vinieron los socios, cuándo y con qué plan, con los pases que leyó el
lector de cada sede (colección asistencias).

Filtros: rango y sede (comunes a todas las pestañas), plan (el plan que tenía el socio el día que vino) y estado del
socio (el de hoy, como en Socios). Reglas de cálculo:
- Tasa de asistencia (tarjeta): socios que vinieron al menos una vez ÷ socios con membresía en algún día del rango.
- Tasa de cada socio (detalle): días que vino ÷ días del rango con su membresía vigente.
- Franjas del mapa: antes de las 9, 9 a 12, 12 a 15, 15 a 18 y desde las 18 (hora de Lima).
"""
import operator
from collections import Counter, defaultdict
from datetime import timedelta
from functools import reduce
from typing import Any

from django.utils import timezone

from asistencias.persistencia.models import Asistencia
from core.identificadores import extraer_codigo
from core.porcentajes import variacion
from planes.persistencia.models import Plan
from sedes.persistencia.models import Sede
from socios.aplicacion.services import dias_aviso
from socios.dominio import estados, fechas
from socios.persistencia.models import Membresia, Socio

from reportes.aplicacion.datos import _documento
from reportes.aplicacion.documento import (
    BARRAS,
    COLUMNAS,
    DONA,
    FECHA_HORA,
    LINEAS,
    NUMERO,
    PORCENTAJE,
    Columna,
    Documento,
    Grafica,
    Tabla,
)
from reportes.dominio.constantes import TOP_PLANES
from reportes.dominio.rango import Rango, tramos

DIAS_SEMANA = ("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")
FRANJAS = ("6–9 AM", "9–12 AM", "12–3 PM", "3–6 PM", "6–9 PM")
LIMITES_FRANJAS = (9, 12, 15, 18)  # una asistencia antes de las 9 va a la primera; desde las 18, a la última


def _franja(hora: int) -> int:
    return sum(1 for limite in LIMITES_FRANJAS if hora >= limite)


def _planes(identificadores) -> list:
    """Los planes elegidos en el filtro (sin elegir, ninguno: no se filtra)."""
    codigos = [codigo for codigo in map(extraer_codigo, identificadores or []) if codigo]
    return list(Plan.objects.filter(codigo__in=codigos)) if codigos else []


def _planes_ids(identificadores):
    """_id de los planes elegidos (None: todos; lista vacía si ninguno existe)."""
    return [plan.pk for plan in _planes(identificadores)] if identificadores else None


def _socios_por_estado(lista):
    """Ids de los socios con alguno de esos estados hoy (None: todos)."""
    if not lista:
        return None
    hoy, aviso = fechas.hoy(), dias_aviso()
    condiciones = reduce(operator.or_, (estados.filtro(estado, hoy, aviso) for estado in lista))
    return set(Socio.objects.filter(condiciones).values_list("id", flat=True))


def _asistencias(sede_id, rango: Rango, filtros: dict) -> list[Asistencia]:
    consulta = Asistencia.objects.filter(dia__gte=rango.desde, dia__lte=rango.hasta)
    if sede_id is not None:
        consulta = consulta.filter(sede_id=sede_id)
    planes_ids = _planes_ids(filtros.get("plan"))
    if planes_ids is not None:
        consulta = consulta.filter(plan_id__in=planes_ids)
    socios_ids = filtros.get("_socios")
    if socios_ids is not None:
        consulta = consulta.filter(socio_id__in=list(socios_ids))
    return list(consulta.only("socio_id", "sede_id", "dia", "fecha", "plan_nombre"))


def _numeros(lista: list[Asistencia]) -> tuple[int, int, float]:
    unicos = len({a.socio_id for a in lista})
    promedio = round(len(lista) / unicos, 1) if unicos else 0.0
    return len(lista), unicos, promedio


def _socios_con_membresia(sede_id, rango: Rango, filtros: dict) -> set:
    """Socios (del alcance y los filtros) con su membresía vigente en algún día del rango."""
    consulta = Membresia.objects.filter(fecha_inicio__lte=rango.hasta, fecha_fin__gte=rango.desde)
    if sede_id is not None:
        consulta = consulta.filter(sede_id=sede_id)
    planes_ids = _planes_ids(filtros.get("plan"))
    if planes_ids is not None:
        consulta = consulta.filter(plan_id__in=planes_ids)
    socios = set(consulta.values_list("socio_id", flat=True))
    activos = set(Socio.objects.filter(pk__in=list(socios), activo=True).values_list("id", flat=True)) if socios else set()
    filtrados = filtros.get("_socios")
    return activos if filtrados is None else activos & filtrados


def _dias_con_membresia(socios_ids, rango: Rango) -> dict:
    """socio_id → días del rango con alguna membresía vigente (sin contar dos veces los que se cruzan)."""
    dias = defaultdict(set)
    if not socios_ids:
        return {}
    for m in Membresia.objects.filter(socio_id__in=list(socios_ids), fecha_inicio__lte=rango.hasta,
                                      fecha_fin__gte=rango.desde).only("socio_id", "fecha_inicio", "fecha_fin"):
        dia = max(m.fecha_inicio, rango.desde)
        while dia <= min(m.fecha_fin, rango.hasta):
            dias[m.socio_id].add(dia)
            dia += timedelta(days=1)
    return {socio: len(conjunto) for socio, conjunto in dias.items()}


def _tarjeta(valor, texto: str, anterior=None, detalle: str = "") -> dict[str, Any]:
    return {"valor": valor, "texto": texto,
            "variacion": variacion(valor, anterior) if anterior is not None else None, "detalle": detalle}


def _numeros_pantalla(sede_id, rango: Rango, filtros: dict) -> tuple[dict[str, Any], list[Asistencia]]:
    filtros = {**filtros, "_socios": _socios_por_estado(filtros.get("estado"))}
    actuales = _asistencias(sede_id, rango, filtros)
    anteriores = _asistencias(sede_id, rango.anterior, filtros)
    total, unicos, promedio = _numeros(actuales)
    total_antes, unicos_antes, promedio_antes = _numeros(anteriores)
    base = _socios_con_membresia(sede_id, rango, filtros)
    vinieron = len({a.socio_id for a in actuales} & base)
    tasa = round(vinieron * 100 / len(base)) if base else 0

    locales = [(a, timezone.localtime(a.fecha)) for a in actuales]
    evolucion = {"etiquetas": [], "asistencias": [], "socios": []}
    for desde, hasta, etiqueta in tramos(rango):
        del_tramo = [a for a in actuales if desde <= a.dia < hasta]
        evolucion["etiquetas"].append(etiqueta)
        evolucion["asistencias"].append(len(del_tramo))
        evolucion["socios"].append(len({a.socio_id for a in del_tramo}))
    por_dia = Counter(local.weekday() for _, local in locales)
    mapa = [[0] * 7 for _ in FRANJAS]
    for _, local in locales:
        mapa[_franja(local.hour)][local.weekday()] += 1
    planes = Counter(a.plan_nombre or "Sin plan" for a in actuales).most_common()
    principales = [{"plan": plan, "total": cantidad} for plan, cantidad in planes[:TOP_PLANES]]
    otros = sum(cantidad for _, cantidad in planes[TOP_PLANES:])
    if otros:
        principales.append({"plan": "Otros", "total": otros})
    for fila in principales:
        fila["porcentaje"] = round(fila["total"] * 100 / total) if total else 0
    datos = {
        "tarjetas": [
            {"etiqueta": "Asistencias totales",
             **_tarjeta(total, f"{total:,}", total_antes, "Pases leídos en el rango")},
            {"etiqueta": "Socios con asistencia",
             **_tarjeta(unicos, f"{unicos:,}", unicos_antes, "Vinieron al menos una vez")},
            {"etiqueta": "Promedio por socio",
             **_tarjeta(promedio, f"{promedio:.1f}", promedio_antes, "Asistencias por socio que vino")},
            {"etiqueta": "Tasa de asistencia",
             **_tarjeta(tasa, f"{tasa}%", detalle=f"{vinieron:,} de {len(base):,} socios con membresía")},
        ],
        "evolucion_asistencias": evolucion,
        "por_dia_semana": [{"nombre": dia, "total": por_dia.get(i, 0)} for i, dia in enumerate(DIAS_SEMANA)],
        "asistencias_por_plan": principales,
        "mapa_horario": {"franjas": list(FRANJAS), "dias": list(DIAS_SEMANA), "valores": mapa},
    }
    if sede_id is None:
        sedes = {s.pk: s.nombre for s in Sede.objects.all()}
        datos["asistencias_por_sede"] = [{"nombre": sedes.get(sede, "Sin sede"), "total": cantidad}
                                         for sede, cantidad in Counter(a.sede_id for a in actuales).most_common()]
    return datos, actuales


def _detalle(actuales: list[Asistencia], rango: Rango) -> list[dict[str, Any]]:
    """Una fila por socio que vino: asistencias, última y su tasa; del que más vino al que menos."""
    por_socio = defaultdict(list)
    for asistencia in actuales:
        por_socio[asistencia.socio_id].append(asistencia)
    socios = {s.pk: s for s in Socio.objects.filter(pk__in=list(por_socio))}
    sedes = {s.pk: s.nombre for s in Sede.objects.all()}
    dias_membresia = _dias_con_membresia(por_socio.keys(), rango)
    filas = []
    for socio_id, lista in por_socio.items():
        socio = socios.get(socio_id)
        if socio is None:
            continue
        dias_vino = len({a.dia for a in lista})
        base = dias_membresia.get(socio_id) or rango.dias
        filas.append({
            "identificador": socio.identificador,
            "socio": socio.nombre_completo,
            "dni": socio.dni,
            "plan": lista[-1].plan_nombre or socio.plan_nombre,
            "sede": sedes.get(socio.sede_id, "Sin sede"),
            "asistencias": len(lista),
            "ultima": max(a.fecha for a in lista),
            "tasa": min(100, round(dias_vino * 100 / base)),
        })
    filas.sort(key=lambda fila: (-fila["asistencias"], fila["socio"]))
    return filas


def _texto_fecha(valor) -> str:
    return f"{timezone.localtime(valor):%d/%m/%Y %H:%M}"


def asistencias(sede_id, rango: Rango, pagina=1, por_pagina=10, **filtros) -> dict[str, Any]:
    datos, actuales = _numeros_pantalla(sede_id, rango, filtros)
    filas = _detalle(actuales, rango)
    total = len(filas)
    paginas = max(1, -(-total // por_pagina))
    pagina = min(max(pagina, 1), paginas)
    inicio = (pagina - 1) * por_pagina
    visibles = filas[inicio:inicio + por_pagina]
    return {**datos, "detalle_asistencias": {
        "filas": [{**fila, "ultima": _texto_fecha(fila["ultima"])} for fila in visibles],
        "total": total, "pagina": pagina, "paginas": paginas, "por_pagina": por_pagina,
        "desde": inicio + 1 if total else 0, "hasta": inicio + len(visibles),
    }}


def documento_asistencias(sede_id, rango: Rango, cuenta, **filtros) -> Documento:
    """Mismas cifras que la pantalla, con el detalle completo y las tablas de las gráficas."""
    datos, actuales = _numeros_pantalla(sede_id, rango, filtros)
    detalle = Tabla("Detalle por socio", [
        Columna("Socio", ancho=28), Columna("DNI", ancho=11), Columna("Plan", ancho=20), Columna("Sede", ancho=22),
        Columna("Asistencias", NUMERO, 12), Columna("Última asistencia", FECHA_HORA, 17),
        Columna("Tasa de asistencia", PORCENTAJE, 12),
    ], [[f["socio"], f["dni"], f["plan"], f["sede"], f["asistencias"], f["ultima"], f["tasa"]]
        for f in _detalle(actuales, rango)])
    evolucion = datos["evolucion_asistencias"]
    tablas = [
        detalle,
        Tabla("Evolución", [Columna("Periodo", ancho=14), Columna("Asistencias", NUMERO), Columna("Socios", NUMERO)],
              [list(fila) for fila in zip(evolucion["etiquetas"], evolucion["asistencias"], evolucion["socios"])],
              Grafica(LINEAS, [1, 2])),
        Tabla("Por día de la semana", [Columna("Día", ancho=10), Columna("Asistencias", NUMERO)],
              [[d["nombre"], d["total"]] for d in datos["por_dia_semana"]], Grafica(COLUMNAS, [1])),
        Tabla("Por plan", [Columna("Plan", ancho=24), Columna("Asistencias", NUMERO), Columna("%", PORCENTAJE)],
              [[p["plan"], p["total"], p["porcentaje"]] for p in datos["asistencias_por_plan"]], Grafica(DONA, [1])),
        # El mapa de calor de la pantalla: una columna por día con sus franjas apiladas
        Tabla("Por horario", [Columna("Franja", ancho=12), *[Columna(d, NUMERO, 8) for d in DIAS_SEMANA]],
              [[franja, *valores] for franja, valores in zip(FRANJAS, datos["mapa_horario"]["valores"])],
              Grafica(COLUMNAS, list(range(1, len(DIAS_SEMANA) + 1)))),
    ]
    if "asistencias_por_sede" in datos:
        tablas.append(Tabla("Por sede", [Columna("Sede", ancho=24), Columna("Asistencias", NUMERO)],
                            [[s["nombre"], s["total"]] for s in datos["asistencias_por_sede"]], Grafica(BARRAS, [1])))
    documento = _documento("Reporte de asistencias", rango, sede_id, cuenta, datos["tarjetas"], tablas)
    planes = _planes(filtros.get("plan"))
    if planes:
        documento.encabezado.insert(2, ("Planes" if len(planes) > 1 else "Plan", ", ".join(p.nombre for p in planes)))
    if filtros.get("estado"):
        nombres = ", ".join(estados.Estado(estado).label for estado in filtros["estado"])
        documento.encabezado.insert(2, ("Estado del socio", nombres))
    return documento
