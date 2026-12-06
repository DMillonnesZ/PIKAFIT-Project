"""
Los números de cada pestaña de Reportes, calculados con los datos reales del sistema.

Cada pestaña tiene dos funciones: la de pantalla (tarjetas, gráficas y la tabla paginada) y la del archivo (un
Documento con las mismas cifras y las tablas completas). sede_id None = todas las sedes.
"""
from collections import Counter, defaultdict
from datetime import timedelta
from decimal import Decimal
from typing import Any

from django.utils import timezone

from bitacora.persistencia.models import RegistroBitacora
from clinicas.persistencia.models import Clinica
from comunicados.persistencia.models import Comunicado
from core.identificadores import extraer_codigo
from core.porcentajes import variacion
from cuenta.aplicacion.alcance import cargo_de, es_general
from cuenta.persistencia.models import Administrador
from cuenta.dominio.roles import Rol
from maquinas.dominio.constantes import Estado as EstadoMaquina
from maquinas.persistencia.models import Maquina, OpcionMaquina
from panel.aplicacion import services as panel
from planes.dominio import textos
from planes.persistencia.models import Plan
from rutinas.persistencia.models import Rutina
from sedes.persistencia.models import Sede
from socios.dominio import estados, fechas, renovaciones
from socios.persistencia.models import Membresia, Socio, TipoMembresia
from socios.aplicacion.services import dias_aviso

from reportes.dominio.actividad import Modulo, accion_de, modulo_de, tipos_de
from reportes.dominio.constantes import TOP_PLANES
from reportes.aplicacion import historial_registro
from reportes.aplicacion.historial_registro import Hecho
from reportes.aplicacion.documento import (
    APILADAS,
    BARRAS,
    DONA,
    FECHA,
    FECHA_HORA,
    LINEAS,
    NUMERO,
    PORCENTAJE,
    SOLES,
    Columna,
    Documento,
    Grafica,
    Tabla,
    tabla_para_pantalla,
)
from reportes.dominio.rango import Rango, tramos

DOS_DECIMALES = Decimal("0.01")
SIN_SEDE = "Sin sede"


# Utilidades
def _socios(sede_id):
    return Socio.objects.all() if sede_id is None else Socio.objects.filter(sede_id=sede_id)


def _membresias(sede_id):
    campos = ("socio_id", "sede_id", "plan_nombre", "precio", "tipo", "fecha_inicio", "fecha_fin", "fecha_registro",
              "registrada_por_nombre")
    consulta = Membresia.objects.all() if sede_id is None else Membresia.objects.filter(sede_id=sede_id)
    return list(consulta.only(*campos))


def _sedes() -> dict:
    return {sede.pk: sede for sede in Sede.objects.all()}


def _dia(membresia) -> Any:
    return fechas.fecha_local(membresia.fecha_registro)


def _en(rango: Rango, membresias) -> list:
    return [m for m in membresias if rango.contiene(_dia(m))]


def _suma(membresias) -> Decimal:
    return sum((Decimal(str(m.precio)) for m in membresias), Decimal("0")).quantize(DOS_DECIMALES)


def _activos_en(dia, membresias, inactivos: set) -> set:
    return {m.socio_id for m in membresias if m.fecha_inicio <= dia <= m.fecha_fin and m.socio_id not in inactivos}


def _tarjeta(valor, texto: str, anterior=None, detalle: str = "") -> dict[str, Any]:
    return {"valor": float(valor) if isinstance(valor, Decimal) else valor, "texto": texto,
            "variacion": variacion(valor, anterior) if anterior is not None else None, "detalle": detalle}


def _numero(valor: int) -> str:
    return f"{valor:,}"


def _porcentaje(parte: int, total: int) -> int:
    return round(parte * 100 / total) if total else 0


def _renovacion(rango: Rango, membresias) -> tuple[int, int]:
    """(renovadas, vencidas) entre las membresías que vencieron en el rango."""
    vencidas = [v for v in renovaciones.vencimientos(membresias, fechas.hoy()) if rango.contiene(v.dia)]
    return sum(1 for v in vencidas if v.renovada), len(vencidas)


def _alcance_texto(sede_id) -> str:
    if sede_id is None:
        return "Todas las sedes"
    sede = Sede.objects.filter(pk=sede_id).first()
    return sede.nombre if sede else SIN_SEDE


def _documento(titulo: str, rango: Rango | None, sede_id, cuenta, indicadores, tablas) -> Documento:
    encabezado = []
    encabezado.append(("Rango", rango.texto) if rango else ("Estado al", fechas.texto(fechas.hoy())))
    encabezado += [("Sede", _alcance_texto(sede_id)), ("Generado por", cuenta.nombre_completo),
                   ("Generado el", f"{timezone.localtime():%d/%m/%Y %H:%M}")]
    return Documento(titulo, encabezado, [(t["etiqueta"], t["texto"]) for t in indicadores], tablas)


# Resumen
def _resumen(sede_id, rango: Rango) -> dict[str, Any]:
    membresias = _membresias(sede_id)
    inactivos = set(_socios(sede_id).filter(activo=False).values_list("id", flat=True))
    actuales, anteriores = _en(rango, membresias), _en(rango.anterior, membresias)
    activos = _activos_en(rango.hasta, membresias, inactivos)
    activos_antes = len(_activos_en(rango.anterior.hasta, membresias, inactivos))
    ingresos, ingresos_antes = _suma(actuales), _suma(anteriores)
    renovadas, vencidas = _renovacion(rango, membresias)

    altas = [fechas.fecha_local(m) for m in _socios(sede_id).values_list("fecha_creacion", flat=True)]
    cortes = tramos(rango)
    evolucion = {
        "etiquetas": [etiqueta for _, _, etiqueta in cortes],
        "socios_nuevos": [sum(1 for dia in altas if desde <= dia < hasta) for desde, hasta, _ in cortes],
        "membresias": [sum(1 for m in actuales if desde <= _dia(m) < hasta) for desde, hasta, _ in cortes],
        "ingresos": [float(_suma([m for m in actuales if desde <= _dia(m) < hasta])) for desde, hasta, _ in cortes],
    }

    por_plan = Counter(m.plan_nombre for m in actuales).most_common()
    planes = [{"plan": plan, "total": total} for plan, total in por_plan[:TOP_PLANES]]
    if len(por_plan) > TOP_PLANES:
        planes.append({"plan": "Otros", "total": sum(total for _, total in por_plan[TOP_PLANES:])})
    for plan in planes:
        plan["porcentaje"] = _porcentaje(plan["total"], len(actuales))

    sedes = _sedes()
    # Un socio cuenta una sola vez: en la sede de la membresía que tenía ese día
    sede_de_socio = {m.socio_id: m.sede_id for m in sorted(membresias, key=lambda m: m.fecha_registro)
                     if m.socio_id in activos and m.fecha_inicio <= rango.hasta <= m.fecha_fin}
    por_sede = Counter(sede_de_socio.values())
    return {
        "tarjetas": [
            {"etiqueta": "Socios activos", **_tarjeta(len(activos), _numero(len(activos)), activos_antes,
                                                       f"Al {fechas.texto(rango.hasta)}")},
            {"etiqueta": "Ingresos", **_tarjeta(ingresos, textos.soles(ingresos), ingresos_antes,
                                                 "Membresías vendidas en el rango")},
            {"etiqueta": "Membresías vendidas", **_tarjeta(len(actuales), _numero(len(actuales)), len(anteriores),
                                                            "Altas y renovaciones")},
            {"etiqueta": "Tasa de renovación",
             **_tarjeta(_porcentaje(renovadas, vencidas), f"{_porcentaje(renovadas, vencidas)}%",
                        detalle=f"{renovadas} de {vencidas} renovaron" if vencidas else "Ninguna venció en el rango")},
        ],
        "evolucion": evolucion,
        "planes": planes,
        "por_sede": sorted(
            ({"sede": sedes[pk].nombre if pk in sedes else SIN_SEDE, "total": total} for pk, total in por_sede.items()),
            key=lambda fila: -fila["total"],
        ),
        "estado_membresias": _estado_membresias(sede_id),
    }


def _estado_membresias(sede_id) -> list[dict[str, Any]]:
    """Socios por estado de su membresía hoy (la misma regla que la lista de Socios)."""
    socios, hoy, aviso = _socios(sede_id), fechas.hoy(), dias_aviso()
    filas = [{"estado": nombre, "total": socios.filter(estados.filtro(clave, hoy, aviso)).count()}
             for clave, nombre in ((estados.Estado.VIGENTE, "Vigentes"), (estados.Estado.POR_VENCER, "Por vencer"),
                                   (estados.Estado.VENCIDA, "Vencidas"), (estados.Estado.POR_INICIAR, "Por iniciar"),
                                   (estados.Estado.INACTIVO, "Desactivados"))]
    # Los tres primeros siempre; "Por iniciar" y "Desactivados" solo si hay alguno
    return filas[:3] + [fila for fila in filas[3:] if fila["total"]]


def resumen(sede_id, rango: Rango, **_) -> dict[str, Any]:
    return _resumen(sede_id, rango)


def documento_resumen(sede_id, rango: Rango, cuenta) -> Documento:
    datos = _resumen(sede_id, rango)
    evolucion = datos["evolucion"]
    tablas = [
        Tabla("Evolución", [Columna("Periodo", ancho=14), Columna("Socios nuevos", NUMERO),
                            Columna("Membresías vendidas", NUMERO), Columna("Ingresos", SOLES)],
              [list(fila) for fila in zip(evolucion["etiquetas"], evolucion["socios_nuevos"],
                                          evolucion["membresias"], [Decimal(str(v)) for v in evolucion["ingresos"]])],
              Grafica(LINEAS, [1, 2])),
        Tabla("Planes vendidos", [Columna("Plan", ancho=30), Columna("Membresías", NUMERO),
                                  Columna("% del total", PORCENTAJE)],
              [[p["plan"], p["total"], p["porcentaje"]] for p in datos["planes"]], Grafica(DONA, [1])),
        Tabla("Socios activos por sede", [Columna("Sede", ancho=30), Columna("Socios activos", NUMERO)],
              [[s["sede"], s["total"]] for s in datos["por_sede"]], Grafica(BARRAS, [1])),
        Tabla("Estado de membresías hoy", [Columna("Estado", ancho=20), Columna("Socios", NUMERO)],
              [[e["estado"], e["total"]] for e in datos["estado_membresias"]], Grafica(BARRAS, [1])),
    ]
    return _documento("Resumen del gimnasio", rango, sede_id, cuenta, datos["tarjetas"], tablas)


# Socios
def _tabla_socios(sede_id) -> Tabla:
    sedes, hoy, aviso = _sedes(), fechas.hoy(), dias_aviso()
    filas = [
        [s.nombre_completo, s.dni, s.correo, s.telefono, sedes[s.sede_id].nombre if s.sede_id in sedes else SIN_SEDE,
         s.plan_nombre, s.fecha_inicio, s.fecha_fin, estados.de(s, hoy, aviso).label,
         fechas.fecha_local(s.fecha_creacion)]
        for s in _socios(sede_id).order_by("apellidos", "nombres")
    ]
    return Tabla("Socios", [
        Columna("Socio", ancho=28), Columna("DNI", ancho=11), Columna("Correo", ancho=30),
        Columna("Teléfono", ancho=13),
        Columna("Sede", ancho=22), Columna("Plan", ancho=20), Columna("Inicio", FECHA, 12), Columna("Fin", FECHA, 12),
        Columna("Estado", ancho=12), Columna("Alta", FECHA, 12),
    ], filas)


def _socios_numeros(sede_id, rango: Rango) -> dict[str, Any]:
    membresias = _membresias(sede_id)
    inactivos = set(_socios(sede_id).filter(activo=False).values_list("id", flat=True))
    altas = [fechas.fecha_local(m) for m in _socios(sede_id).values_list("fecha_creacion", flat=True)]
    nuevas = sum(1 for dia in altas if rango.contiene(dia))
    nuevas_antes = sum(1 for dia in altas if rango.anterior.contiene(dia))
    renovadas = [m for m in _en(rango, membresias) if m.tipo == TipoMembresia.RENOVACION]
    renovadas_antes = [m for m in _en(rango.anterior, membresias) if m.tipo == TipoMembresia.RENOVACION]
    sin_renovar = [v for v in renovaciones.vencimientos(membresias, fechas.hoy())
                   if rango.contiene(v.dia) and not v.renovada]
    activos = _activos_en(rango.hasta, membresias, inactivos)
    hoy = fechas.hoy()
    por_plan = Counter(_socios(sede_id).filter(activo=True, fecha_inicio__lte=hoy, fecha_fin__gte=hoy)
                       .values_list("plan_nombre", flat=True)).most_common()
    return {
        "tarjetas": [
            {"etiqueta": "Socios nuevos", **_tarjeta(nuevas, _numero(nuevas), nuevas_antes, "Altas en el rango")},
            {"etiqueta": "Renovaciones", **_tarjeta(len(renovadas), _numero(len(renovadas)), len(renovadas_antes),
                                                     "Membresías renovadas")},
            {"etiqueta": "Vencidas sin renovar", **_tarjeta(len(sin_renovar), _numero(len(sin_renovar)),
                                                             detalle="Vencieron en el rango")},
            {"etiqueta": "Socios activos", **_tarjeta(len(activos), _numero(len(activos)),
                                                       detalle=f"Al {fechas.texto(rango.hasta)}")},
        ],
        "por_plan": [{"plan": plan, "total": total} for plan, total in por_plan],
        "estado_membresias": _estado_membresias(sede_id),
    }


def socios(sede_id, rango: Rango, pagina=1, por_pagina=10) -> dict[str, Any]:
    return {**_socios_numeros(sede_id, rango), "tabla": tabla_para_pantalla(_tabla_socios(sede_id), pagina, por_pagina)}


def documento_socios(sede_id, rango: Rango, cuenta) -> Documento:
    datos = _socios_numeros(sede_id, rango)
    planes = Tabla("Socios activos por plan", [Columna("Plan", ancho=30), Columna("Socios activos", NUMERO)],
                   [[p["plan"], p["total"]] for p in datos["por_plan"]], Grafica(BARRAS, [1]))
    estado = Tabla("Estado de membresías hoy", [Columna("Estado", ancho=20), Columna("Socios", NUMERO)],
                   [[e["estado"], e["total"]] for e in datos["estado_membresias"]], Grafica(BARRAS, [1]))
    return _documento("Reporte de socios", rango, sede_id, cuenta, datos["tarjetas"],
                      [_tabla_socios(sede_id), planes, estado])


# Ventas
def _ventas_numeros(sede_id, rango: Rango) -> tuple[dict[str, Any], list]:
    membresias = _membresias(sede_id)
    actuales, anteriores = _en(rango, membresias), _en(rango.anterior, membresias)
    ingresos, ingresos_antes = _suma(actuales), _suma(anteriores)
    promedio = (ingresos / len(actuales)).quantize(DOS_DECIMALES) if actuales else Decimal("0.00")
    altas = sum(1 for m in actuales if m.tipo == TipoMembresia.ALTA)
    cortes = tramos(rango)
    sedes = _sedes()

    def agrupar(clave):
        grupos: dict[str, list] = defaultdict(list)
        for m in actuales:
            grupos[clave(m)].append(m)
        return sorted(({"nombre": nombre, "cantidad": len(lista), "ingresos": float(_suma(lista)),
                        "ingresos_texto": textos.soles(_suma(lista))} for nombre, lista in grupos.items()),
                      key=lambda fila: -fila["ingresos"])

    return {
        "tarjetas": [
            {"etiqueta": "Ingresos", **_tarjeta(ingresos, textos.soles(ingresos), ingresos_antes, "En el rango")},
            {"etiqueta": "Membresías vendidas", **_tarjeta(len(actuales), _numero(len(actuales)), len(anteriores),
                                                            f"{altas} altas · {len(actuales) - altas} renovaciones")},
            {"etiqueta": "Precio promedio", **_tarjeta(promedio, textos.soles(promedio), detalle="Por membresía")},
            {"etiqueta": "Renovaciones", **_tarjeta(_porcentaje(len(actuales) - altas, len(actuales)),
                                                     f"{_porcentaje(len(actuales) - altas, len(actuales))}%",
                                                     detalle="De las ventas")},
        ],
        "ingresos": {"etiquetas": [etiqueta for _, _, etiqueta in cortes],
                     "valores": [float(_suma([m for m in actuales if desde <= _dia(m) < hasta]))
                                 for desde, hasta, _ in cortes]},
        "por_plan": agrupar(lambda m: m.plan_nombre),
        "por_sede": agrupar(lambda m: sedes[m.sede_id].nombre if m.sede_id in sedes else SIN_SEDE),
    }, actuales


def _tabla_ventas(actuales) -> Tabla:
    socios = {s.pk: s for s in Socio.objects.filter(pk__in=list({m.socio_id for m in actuales}))} if actuales else {}
    sedes = _sedes()
    filas = []
    for m in sorted(actuales, key=lambda m: m.fecha_registro, reverse=True):
        socio = socios.get(m.socio_id)
        filas.append([m.fecha_registro, socio.nombre_completo if socio else "Socio eliminado",
                      socio.dni if socio else "", m.plan_nombre, TipoMembresia(m.tipo).label,
                      Decimal(str(m.precio)), sedes[m.sede_id].nombre if m.sede_id in sedes else SIN_SEDE,
                      m.registrada_por_nombre])
    return Tabla("Membresías vendidas", [
        Columna("Fecha", FECHA_HORA, 17), Columna("Socio", ancho=28), Columna("DNI", ancho=11),
        Columna("Plan", ancho=20), Columna("Tipo", ancho=12), Columna("Precio", SOLES, 12),
        Columna("Sede", ancho=22), Columna("Registrada por", ancho=24),
    ], filas)


def ventas(sede_id, rango: Rango, pagina=1, por_pagina=10) -> dict[str, Any]:
    datos, actuales = _ventas_numeros(sede_id, rango)
    return {**datos, "tabla": tabla_para_pantalla(_tabla_ventas(actuales), pagina, por_pagina)}


def documento_ventas(sede_id, rango: Rango, cuenta) -> Documento:
    datos, actuales = _ventas_numeros(sede_id, rango)
    columnas = [Columna("Nombre", ancho=30), Columna("Membresías", NUMERO), Columna("Ingresos", SOLES)]
    tablas = [
        _tabla_ventas(actuales),
        Tabla("Ingresos por periodo", [Columna("Periodo", ancho=14), Columna("Ingresos", SOLES)],
              [[e, Decimal(str(v))] for e, v in zip(datos["ingresos"]["etiquetas"], datos["ingresos"]["valores"])],
              Grafica(LINEAS, [1])),
        Tabla("Ingresos por plan", columnas, [[f["nombre"], f["cantidad"], Decimal(str(f["ingresos"]))]
                                              for f in datos["por_plan"]], Grafica(BARRAS, [2])),
        Tabla("Ingresos por sede", columnas, [[f["nombre"], f["cantidad"], Decimal(str(f["ingresos"]))]
                                              for f in datos["por_sede"]], Grafica(BARRAS, [2])),
    ]
    return _documento("Reporte de ventas", rango, sede_id, cuenta, datos["tarjetas"], tablas)


# Actividad (solo la gerencia general): la bitácora con filtros (HU-008)
def modulo(tipo: str) -> str:
    """En qué parte del panel ocurrió el evento."""
    return modulo_de(tipo).label


def _registros(rango: Rango):
    desde = fechas.inicio_del_dia(rango.desde)
    hasta = fechas.inicio_del_dia(rango.hasta + timedelta(days=1))
    return RegistroBitacora.objects.filter(fecha__gte=desde, fecha__lt=hasta)


def _base(rango: Rango, registro: str):
    """
    Eventos del rango. Con registro (el historial de un plan, una clínica, un comunicado…) van todos los de ese
    registro, de cualquier fecha: así se ve su historia completa.
    """
    if registro:
        return RegistroBitacora.objects.filter(afectado=extraer_codigo(registro) or "-")
    return _registros(rango)


def _filtrar(registros, modulo="", accion="", responsable=""):
    if modulo:
        registros = registros.filter(tipo__in=tipos_de(modulo))
    if accion:
        registros = registros.filter(tipo=accion)
    if responsable:
        registros = registros.filter(realizado_por=responsable)
    return registros


def _responsables(base, extras: list[Hecho] = ()) -> list[dict[str, str]]:
    """Quienes hicieron algo (en el rango o en el registro), con su nombre más reciente, por nombre."""
    nombres: dict[str, str] = {}
    for codigo, nombre in base.order_by("-fecha").values_list("realizado_por", "realizado_por_nombre"):
        nombres.setdefault(codigo, nombre)
    for hecho in extras:
        if hecho.responsable:
            nombres.setdefault(hecho.responsable, hecho.responsable_nombre)
    return [{"valor": codigo, "texto": nombre} for codigo, nombre in sorted(nombres.items(), key=lambda par: par[1])]


# Eventos que guardan el nombre del registro en valor_anterior (comunicados siempre; planes al eliminarse)
NOMBRE_EN_VALOR_ANTERIOR = {Modulo.COMUNICADOS, Modulo.PLANES}


def _nombre_actual(codigo: str) -> str:
    """Nombre del registro buscado directamente (los cargados con datos de prueba no tienen eventos en la bitácora)."""
    for modelo, campo in ((Clinica, "nombre"), (Plan, "nombre"), (Comunicado, "titulo"), (Sede, "nombre"),
                          (Maquina, "nombre"), (Rutina, "nombre"), (Socio, "nombre_completo")):
        objeto = modelo.objects.filter(codigo=codigo).first() if codigo else None
        if objeto is not None:
            return getattr(objeto, campo, "") or ""
    return ""


def _registro(registro: str, base, total: int) -> dict[str, str] | None:
    """
    Nombre del registro cuyo historial se ve (el actual, o el que quedó en la bitácora si ya no está) y cuántos cambios
    tiene: sin cambios, el panel muestra un aviso en lugar de números vacíos.
    """
    if not registro:
        return None
    eventos = list(base.order_by("-fecha")[:50])
    codigo = extraer_codigo(registro) or ""
    nombre = panel.nombres_de(eventos).get(codigo) or next(
        (evento.valor_anterior for evento in eventos if modulo_de(evento.tipo) in NOMBRE_EN_VALOR_ANTERIOR
         and evento.valor_anterior), "") or _nombre_actual(codigo)
    return {"identificador": registro, "nombre": nombre, "cambios": total}


def _acciones(total: int) -> str:
    return f"{total} {'acción' if total == 1 else 'acciones'}"


def _actividad_numeros(rango: Rango, modulo="", accion="", responsable="", registro="") -> tuple[dict[str, Any], list]:
    filtros = {"modulo": modulo, "accion": accion, "responsable": responsable}
    base = _base(rango, registro)
    registros = list(_filtrar(base, **filtros).order_by("-fecha"))
    extras: list[Hecho] = []
    if registro:
        # Lo que vivió el registro aunque se haya cargado con los datos iniciales (atenciones, ventas, publicación…)
        extras = historial_registro.hechos(extraer_codigo(registro) or "", set(base.values_list("tipo", flat=True)))
        registros = sorted(registros + historial_registro.filtrar(extras, **filtros), key=lambda r: r.fecha,
                           reverse=True)
    # Sin comparación en el historial de un registro: no depende del rango
    anteriores = None if registro else _filtrar(_registros(rango.anterior), **filtros).count()
    por_modulo = Counter(_modulo_de(r) for r in registros).most_common()
    personas = Counter(_persona(r) for r in registros).most_common()
    return {
        "tarjetas": [
            {"etiqueta": "Acciones", **_tarjeta(len(registros), _numero(len(registros)), anteriores,
                                                 "Cambios hechos en el panel")},
            {"etiqueta": "Personas", **_tarjeta(len(personas), _numero(len(personas)),
                                                 detalle="Hicieron al menos un cambio")},
            {"etiqueta": "Módulo más usado", **_tarjeta(por_modulo[0][1] if por_modulo else 0,
                                                         por_modulo[0][0] if por_modulo else "—",
                                                         detalle=_acciones(por_modulo[0][1]) if por_modulo else "")},
            {"etiqueta": "Más activo", **_tarjeta(personas[0][1] if personas else 0,
                                                   personas[0][0] if personas else "—",
                                                   detalle=_acciones(personas[0][1]) if personas else "")},
        ],
        "por_modulo": [{"nombre": nombre, "total": total} for nombre, total in por_modulo],
        "por_persona": [{"nombre": nombre, "total": total} for nombre, total in personas[:8]],
        "responsables": _responsables(base, extras),
        "registro": _registro(registro, base, len(registros)),
    }, registros


def _modulo_de(registro) -> str:
    return registro.modulo if isinstance(registro, Hecho) else modulo_de(registro.tipo).label


def _persona(registro) -> str:
    return registro.responsable_nombre if isinstance(registro, Hecho) else registro.realizado_por_nombre


def _tabla_actividad(registros) -> Tabla:
    nombres = panel.nombres_de([r for r in registros if not isinstance(r, Hecho)])

    def fila(r):
        if isinstance(r, Hecho):
            return [r.fecha, r.responsable_nombre, r.accion, r.modulo]
        return [r.fecha, r.realizado_por_nombre, panel.describir(r, nombres), modulo(r.tipo)]

    return Tabla("Actividad", [
        Columna("Fecha", FECHA_HORA, 17), Columna("Responsable", ancho=26), Columna("Acción", ancho=60),
        Columna("Módulo", ancho=16),
    ], [fila(r) for r in registros])


def actividad(sede_id, rango: Rango, pagina=1, por_pagina=10, **filtros) -> dict[str, Any]:
    """filtros: modulo, accion, responsable y registro (los de la pestaña; vacíos = sin filtrar)."""
    datos, registros = _actividad_numeros(rango, **filtros)
    # Solo se describen los de la página (los nombres se buscan en la base)
    total = len(registros)
    paginas = max(1, -(-total // por_pagina))
    pagina = min(max(pagina, 1), paginas)
    inicio = (pagina - 1) * por_pagina
    tabla = tabla_para_pantalla(_tabla_actividad(registros[inicio:inicio + por_pagina]))
    tabla.update({"total": total, "pagina": pagina, "paginas": paginas, "por_pagina": por_pagina,
                  "desde": inicio + 1 if total else 0, "hasta": inicio + len(tabla["filas"])})
    return {**datos, "tabla": tabla}


def _texto_filtros(datos: dict[str, Any], modulo="", accion="", responsable="", registro="") -> list[tuple[str, str]]:
    """Filtros aplicados, para el encabezado del archivo."""
    lineas = []
    if datos["registro"]:
        lineas.append(("Historial de", datos["registro"]["nombre"] or "Registro"))
    if modulo:
        lineas.append(("Módulo", Modulo(modulo).label))
    if accion:
        lineas.append(("Acción", accion_de(accion)))
    if responsable:
        lineas.append(("Responsable", next((r["texto"] for r in datos["responsables"] if r["valor"] == responsable),
                                           responsable)))
    return lineas


def documento_actividad(sede_id, rango: Rango, cuenta, **filtros) -> Documento:
    datos, registros = _actividad_numeros(rango, **filtros)
    modulos = Tabla("Acciones por módulo", [Columna("Módulo", ancho=24), Columna("Acciones", NUMERO)],
                    [[m["nombre"], m["total"]] for m in datos["por_modulo"]], Grafica(BARRAS, [1]))
    personas = Tabla("Acciones por persona", [Columna("Persona", ancho=30), Columna("Acciones", NUMERO)],
                     [[p["nombre"], p["total"]] for p in datos["por_persona"]], Grafica(BARRAS, [1]))
    doc = _documento("Reporte de actividad", rango, None, cuenta, datos["tarjetas"],
                     [_tabla_actividad(registros), modulos, personas])
    if filtros.get("registro"):
        doc.encabezado[0] = ("Rango", "Todo el historial")
    doc.encabezado[1:1] = _texto_filtros(datos, **filtros)
    return doc


# Personal (solo la gerencia general): la gerencia y los jefes; los recepcionistas los gestiona cada clínica
def _personal_numeros(rango: Rango) -> tuple[dict[str, Any], Tabla]:
    cuentas = list(Administrador.objects.filter(eliminado=False).exclude(rol=Rol.RECEPCIONISTA_CLINICA)
                   .order_by("apellidos", "nombres"))
    acciones = Counter(_registros(rango).values_list("realizado_por", flat=True))
    sedes = _sedes()
    clinicas = {c.pk: f"{c.nombre} (eliminada)" if c.eliminada else c.nombre for c in Clinica.objects.all()}

    def estado(cuenta) -> str:
        if cuenta.pendiente_activacion:
            return "Pendiente de activar"
        return "Activa" if cuenta.activo else "Desactivada"

    def asignacion(cuenta) -> str:
        if cuenta.rol != Rol.ADMINISTRADOR_GIMNASIO:
            return clinicas.get(cuenta.clinica_id, "Sin clínica")
        if es_general(cuenta):
            return "Todas las sedes"
        return sedes[cuenta.sede_id].nombre if cuenta.sede_id in sedes else SIN_SEDE

    estados_cuentas = Counter(estado(c) for c in cuentas)
    tabla = Tabla("Personal", [
        Columna("Nombre", ancho=28), Columna("Correo", ancho=30), Columna("Cargo", ancho=20),
        Columna("Asignación", ancho=24), Columna("Estado", ancho=18), Columna("Acciones en el rango", NUMERO, 12),
        Columna("Último acceso", FECHA_HORA, 17),
    ], [[c.nombre_completo, c.correo, cargo_de(c).label, asignacion(c), estado(c),
         acciones.get(c.codigo, 0), c.last_login] for c in cuentas])
    return {
        "tarjetas": [
            {"etiqueta": "Cuentas", **_tarjeta(len(cuentas), _numero(len(cuentas)),
                                                detalle="Gerencia y jefes")},
            {"etiqueta": "Activas", **_tarjeta(estados_cuentas["Activa"], _numero(estados_cuentas["Activa"]),
                                                detalle="Pueden entrar al panel")},
            {"etiqueta": "Pendientes de activar",
             **_tarjeta(estados_cuentas["Pendiente de activar"], _numero(estados_cuentas["Pendiente de activar"]),
                        detalle="Aún sin contraseña")},
            {"etiqueta": "Desactivadas", **_tarjeta(estados_cuentas["Desactivada"],
                                                     _numero(estados_cuentas["Desactivada"]),
                                                     detalle="Sin acceso")},
        ],
        "por_rol": [{"nombre": nombre, "total": total}
                    for nombre, total in Counter(fila[2] for fila in tabla.filas).most_common()],
        "por_estado": [{"nombre": nombre, "total": estados_cuentas[nombre]}
                       for nombre in ("Activa", "Pendiente de activar", "Desactivada")],
    }, tabla


def personal(sede_id, rango: Rango, pagina=1, por_pagina=10) -> dict[str, Any]:
    datos, tabla = _personal_numeros(rango)
    return {**datos, "tabla": tabla_para_pantalla(tabla, pagina, por_pagina)}


def documento_personal(sede_id, rango: Rango, cuenta) -> Documento:
    datos, tabla = _personal_numeros(rango)
    roles = Tabla("Cuentas por rol", [Columna("Rol", ancho=30), Columna("Cuentas", NUMERO)],
                  [[r["nombre"], r["total"]] for r in datos["por_rol"]], Grafica(BARRAS, [1]))
    estados_cuentas = Tabla("Cuentas por estado", [Columna("Estado", ancho=30), Columna("Cuentas", NUMERO)],
                            [[e["nombre"], e["total"]] for e in datos["por_estado"]], Grafica(BARRAS, [1]))
    return _documento("Reporte de personal", rango, None, cuenta, datos["tarjetas"], [tabla, roles, estados_cuentas])


# Instalaciones (estado actual; el rango no aplica)
def _instalaciones_numeros(sede_id) -> tuple[dict[str, Any], list[Tabla]]:
    sedes = Sede.objects.filter(eliminada=False).order_by("-principal", "nombre")
    if sede_id is not None:
        sedes = sedes.filter(pk=sede_id)
    sedes = list(sedes)
    maquinas = list(Maquina.objects.filter(eliminada=False, sede_id__in=[s.pk for s in sedes])
                    .only("sede_id", "estado", "categoria_id"))
    hoy = fechas.hoy()
    activos = Counter(Socio.objects.filter(activo=True, fecha_inicio__lte=hoy, fecha_fin__gte=hoy,
                                           sede_id__in=[s.pk for s in sedes]).values_list("sede_id", flat=True))
    por_sede = defaultdict(Counter)
    for m in maquinas:
        por_sede[m.sede_id][m.estado] += 1
    operativas = sum(1 for m in maquinas if m.estado == EstadoMaquina.OPERATIVA)
    categorias = {o.pk: o.nombre for o in OpcionMaquina.objects.filter(tipo="categoria")}
    por_categoria = defaultdict(Counter)
    for m in maquinas:
        por_categoria[categorias.get(m.categoria_id, "Sin categoría")][m.estado] += 1
    clinicas = list(Clinica.objects.filter(eliminada=False).order_by("nombre"))

    tabla_sedes = Tabla("Sedes", [
        Columna("Sede", ancho=26), Columna("Estado", ancho=16), Columna("Socios activos", NUMERO, 12),
        Columna("Máquinas", NUMERO, 11), Columna("Operativas", NUMERO, 11), Columna("En mantenimiento", NUMERO, 15),
        Columna("Fuera de servicio", NUMERO, 15),
    ], [[s.nombre, ("Principal" if s.principal else "Activa") if s.activa else "Inactiva", activos.get(s.pk, 0),
         sum(por_sede[s.pk].values()), por_sede[s.pk][EstadoMaquina.OPERATIVA],
         por_sede[s.pk][EstadoMaquina.MANTENIMIENTO], por_sede[s.pk][EstadoMaquina.FUERA_SERVICIO]] for s in sedes],
        Grafica(APILADAS, [4, 5, 6]))
    tabla_categorias = Tabla("Máquinas por categoría", [
        Columna("Categoría", ancho=26), Columna("Máquinas", NUMERO, 11), Columna("Operativas", NUMERO, 11),
        Columna("No disponibles", NUMERO, 14),
    ], sorted(([nombre, sum(c.values()), c[EstadoMaquina.OPERATIVA], sum(c.values()) - c[EstadoMaquina.OPERATIVA]]
               for nombre, c in por_categoria.items()), key=lambda fila: -fila[1]), Grafica(APILADAS, [2, 3]))
    tabla_clinicas = Tabla("Clínicas afiliadas", [
        Columna("Clínica", ancho=30), Columna("Distrito", ancho=20), Columna("Teléfono", ancho=13),
        Columna("Estado", ancho=12),
    ], [[c.nombre, c.distrito, c.telefono, "Activa" if c.activa else "Inactiva"] for c in clinicas])
    datos = {
        "tarjetas": [
            {"etiqueta": "Sedes activas", **_tarjeta(sum(1 for s in sedes if s.activa),
                                                      _numero(sum(1 for s in sedes if s.activa)),
                                                      detalle=f"De {len(sedes)} registradas")},
            {"etiqueta": "Máquinas", **_tarjeta(len(maquinas), _numero(len(maquinas)), detalle="Registradas")},
            {"etiqueta": "Operativas", **_tarjeta(_porcentaje(operativas, len(maquinas)),
                                                   f"{_porcentaje(operativas, len(maquinas))}%",
                                                   detalle=f"{operativas} disponibles para los socios")},
            {"etiqueta": "Clínicas afiliadas", **_tarjeta(sum(1 for c in clinicas if c.activa),
                                                           _numero(sum(1 for c in clinicas if c.activa)),
                                                           detalle="Activas")},
        ],
        "maquinas_por_sede": [{"sede": fila[0], "operativas": fila[4], "mantenimiento": fila[5],
                               "fuera_servicio": fila[6]} for fila in tabla_sedes.filas],
        "socios_por_sede": [{"nombre": fila[0], "total": fila[2]} for fila in tabla_sedes.filas],
    }
    return datos, [tabla_sedes, tabla_categorias, tabla_clinicas]


def instalaciones(sede_id, rango: Rango, **_) -> dict[str, Any]:
    datos, tablas = _instalaciones_numeros(sede_id)
    return {**datos, "tablas": [tabla_para_pantalla(tabla) for tabla in tablas]}


def documento_instalaciones(sede_id, rango: Rango, cuenta) -> Documento:
    datos, tablas = _instalaciones_numeros(sede_id)
    return _documento("Reporte de instalaciones", None, sede_id, cuenta, datos["tarjetas"], tablas)
