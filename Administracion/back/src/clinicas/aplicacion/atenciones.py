"""
Recepción de la clínica: atender al socio que pidió su atención en la app.

1. El socio elige la clínica en la app y pide la atención (la crea el back del socio; vale hasta el final del día).
2. En recepción lo buscan por su DNI entre las pendientes de la clínica y presionan "Generar QR".
3. El socio escanea el QR con la app y el back del socio la marca atendida. La pantalla del panel consulta el estado
   para mostrar "Atención registrada".
El QR dura lo que diga el parámetro "Vigencia del pase médico" y sirve una sola vez; si vence, la recepción genera
otro (el socio no puede renovarlo: el QR prueba que estuvo en el mostrador).
Alcance: el personal de una clínica solo ve las atenciones de su clínica. El recepcionista ve el historial de hoy;
el jefe de la clínica, cualquier rango de fechas y las estadísticas.
Privacidad: la clínica ve del socio solo su nombre y DNI. La membresía es asunto del gimnasio: la valida el back del
socio cuando pide la atención, y la clínica nunca la ve ni la vuelve a revisar.
"""
import math
import secrets
from datetime import date, datetime, timedelta, timezone as dt_timezone
from io import BytesIO

import segno
from django.utils import timezone

from core.excepciones import OperacionNoPermitida, RecursoNoEncontrado
from core.identificadores import extraer_codigo
from core.porcentajes import variacion
from cuenta.dominio.roles import Rol
from cuenta.persistencia.models import Administrador
from parametros.aplicacion import services as parametros
from parametros.dominio.catalogo import CLAVE_PASE_MEDICO_MINUTOS
from socios.dominio import fechas
from socios.persistencia.models import Socio

from clinicas.dominio import horarios
from clinicas.persistencia import atenciones
from clinicas.persistencia.models import Clinica

PREFIJO_QR = "pikafit:atencion:"  # lo que lleva el QR: la app lo envía al back del socio
POR_PAGINA = 20
POR_PAGINA_PENDIENTES = 8
ULTIMAS = 5  # últimas atendidas en el Inicio del administrador
PERIODOS_PANEL = (7, 30, 90)  # días que se pueden elegir en el Inicio
MAX_RECEPCIONISTAS = 5  # porciones de la gráfica de atenciones por recepcionista
MUESTRA_PERSONAS = 8  # socios con nombre en cada tarjeta (círculos y lista del "+N")


def _utc(valor):
    """Las fechas que escribe Spring llegan sin zona: son UTC."""
    if isinstance(valor, datetime) and timezone.is_naive(valor):
        return valor.replace(tzinfo=dt_timezone.utc)
    return valor


def _iso(valor) -> str | None:
    valor = _utc(valor)
    return valor.strftime("%Y-%m-%dT%H:%M:%SZ") if valor else None


def _socios_por_dni(dni: str):
    """Ids de los socios cuyo DNI empieza con lo escrito (None si no se filtra)."""
    dni = "".join(caracter for caracter in (dni or "") if caracter.isdigit())
    if not dni:
        return None
    return list(Socio.objects.filter(dni__startswith=dni).values_list("id", flat=True))


def _socios_por_id(ids) -> dict:
    ids = set(ids)
    return {socio.pk: socio for socio in Socio.objects.filter(pk__in=ids)} if ids else {}


def _socio(socio) -> dict | None:
    """Lo único que la clínica ve del socio."""
    if socio is None:
        return None
    return {"identificador": socio.identificador, "nombre_completo": socio.nombre_completo, "dni": socio.dni}


def _fila(atencion: dict, socio) -> dict:
    qr = atencion.get("qr") or {}
    qr_expira = _utc(qr.get("expira"))
    return {
        "codigo": atencion["codigo"],
        "estado": atencion["estado"],
        "socio": _socio(socio),
        "creada_en": _iso(atencion.get("creada_en")),
        "vence_en": _iso(atencion.get("vence_en")),
        "atendida_en": _iso(atencion.get("atendida_en")),
        "qr_vigente_hasta": _iso(qr_expira) if qr_expira and qr_expira > timezone.now() else None,
        "qr_generado": bool(qr),
        "atendida_por": qr.get("generado_por_nombre") if atencion["estado"] == atenciones.ATENDIDA else None,
    }


def _personas(clinica_id, estado, desde=None) -> dict:
    """Socios de una tarjeta para los círculos: nombre y DNI (lo único que la clínica ve de ellos)."""
    ids, total = atenciones.socios_recientes(clinica_id, estado, desde, MUESTRA_PERSONAS)
    socios_por_id = _socios_por_id(ids)
    lista = [{"identificador": socio.identificador, "nombre": socio.nombre_completo, "detalle": f"DNI {socio.dni}"}
             for socio in (socios_por_id.get(socio_id) for socio_id in ids) if socio is not None]
    return {"total": total, "lista": lista}


def _filas(lista) -> list[dict]:
    socios_por_id = _socios_por_id(atencion["socio_id"] for atencion in lista)
    return [_fila(atencion, socios_por_id.get(atencion["socio_id"])) for atencion in lista]


def _pagina(resultados: list, total: int, pagina: int, por_pagina: int) -> dict:
    inicio = (pagina - 1) * por_pagina
    return {"resultados": resultados, "total": total, "pagina": pagina,
            "paginas": max(1, math.ceil(total / por_pagina)), "por_pagina": por_pagina,
            "desde": inicio + 1 if resultados else 0, "hasta": inicio + len(resultados)}


def _obtener(cuenta, codigo) -> dict:
    atencion = atenciones.de_la_clinica(cuenta.clinica_id, (codigo or "").strip().lower())
    if atencion is None:
        raise RecursoNoEncontrado("La atención no existe.")
    return atencion


# Recepción
def pendientes(cuenta, filtros: dict) -> dict:
    """
    Socios que pidieron su atención hoy en esta clínica (filtro por DNI), en orden de llegada y por páginas. Si la
    página pedida quedó vacía (se atendieron o vencieron las de la última), se devuelve la última que tiene.
    """
    socios = _socios_por_dni(filtros.get("dni", ""))
    por_pagina = filtros.get("por_pagina") or POR_PAGINA_PENDIENTES
    pagina = filtros.get("pagina", 1)

    def de_la_pagina(numero):
        return atenciones.pendientes(cuenta.clinica_id, socios, saltar=(numero - 1) * por_pagina, limite=por_pagina)

    filas, total = de_la_pagina(pagina)
    if not filas and pagina > 1 and total:
        pagina = math.ceil(total / por_pagina)
        filas, total = de_la_pagina(pagina)
    return _pagina(_filas(filas), total, pagina, por_pagina)


def generar_qr(cuenta, codigo) -> dict:
    """QR nuevo para que el socio lo escanee (reemplaza el anterior). SVG listo para mostrar en pantalla."""
    atencion = _obtener(cuenta, codigo)
    if atencion["estado"] != atenciones.PENDIENTE:
        raise OperacionNoPermitida("Esta atención ya está registrada.")
    if _utc(atencion["vence_en"]) <= timezone.now():
        raise OperacionNoPermitida("La solicitud venció. Pide al socio que vuelva a pedir su atención en PikaFit.")
    # Solo en el horario de atención de la clínica (el socio tampoco puede pedirla fuera de él)
    clinica = Clinica.objects.filter(pk=cuenta.clinica_id).only("horario").first()
    if clinica is None or not horarios.abierta(clinica.horario, timezone.localtime()):
        raise OperacionNoPermitida("La clínica está fuera de su horario de atención: el QR se genera cuando atiende.")
    minutos = parametros.obtener_valor(CLAVE_PASE_MEDICO_MINUTOS)
    expira = timezone.now() + timedelta(minutes=minutos)
    token = secrets.token_urlsafe(32)
    if not atenciones.poner_qr(cuenta.clinica_id, atencion["codigo"], token, expira, cuenta):
        raise OperacionNoPermitida("Esta atención ya no está pendiente.")
    # Con viewBox y sin ancho fijo: el QR llena y queda centrado en el recuadro blanco de la pantalla, del tamaño
    # que este tenga. El margen blanco lo da ese recuadro
    svg = BytesIO()
    segno.make(f"{PREFIJO_QR}{token}", error="m").save(svg, kind="svg", border=0, omitsize=True, xmldecl=False,
                                                       svgns=True, dark="#111827")
    return {"codigo": atencion["codigo"], "svg": svg.getvalue().decode("utf-8"), "expira_en": _iso(expira),
            "segundos": minutos * 60}


def estado(cuenta, codigo) -> dict:
    """Para que la pantalla del QR sepa cuándo el socio ya lo escaneó."""
    atencion = _obtener(cuenta, codigo)
    return _filas([atencion])[0]


# Historial y resumen
def _limites(dia_desde: date | None, dia_hasta: date | None):
    desde = fechas.inicio_del_dia(dia_desde) if dia_desde else None
    hasta = fechas.inicio_del_dia(dia_hasta + timedelta(days=1)) if dia_hasta else None
    return desde, hasta


def _rango_de(cuenta, filtros: dict):
    """El recepcionista solo ve hoy; el administrador, el rango que elija."""
    if cuenta.rol == Rol.RECEPCIONISTA_CLINICA:
        hoy = fechas.hoy()
        return _limites(hoy, hoy)
    return _limites(filtros.get("desde"), filtros.get("hasta"))


def historial(cuenta, filtros: dict) -> dict:
    """Atendidas de la clínica, la más reciente primero."""
    desde, hasta = _rango_de(cuenta, filtros)
    por_pagina = filtros.get("por_pagina") or POR_PAGINA
    pagina = filtros.get("pagina", 1)
    filas, total = atenciones.atendidas(cuenta.clinica_id, desde, hasta, _socios_por_dni(filtros.get("dni", "")),
                                        saltar=(pagina - 1) * por_pagina, limite=por_pagina)
    return _pagina(_filas(filas), total, pagina, por_pagina)


def resumen(cuenta) -> dict:
    """
    Tarjetas del Inicio de la recepción: pendientes ahora, atendidas hoy y en los últimos 7 días, con los socios de
    cada una.
    """
    hoy = fechas.hoy()
    clinica_id = cuenta.clinica_id
    desde_hoy, desde_semana = fechas.inicio_del_dia(hoy), fechas.inicio_del_dia(hoy - timedelta(days=6))
    return {
        "pendientes": atenciones.contar(clinica_id, atenciones.PENDIENTE),
        "atendidas_hoy": atenciones.contar(clinica_id, atenciones.ATENDIDA, desde_hoy),
        "atendidas_semana": atenciones.contar(clinica_id, atenciones.ATENDIDA, desde_semana),
        "personas": {
            "pendientes": _personas(clinica_id, atenciones.PENDIENTE),
            "atendidas_hoy": _personas(clinica_id, atenciones.ATENDIDA, desde_hoy),
            "atendidas_semana": _personas(clinica_id, atenciones.ATENDIDA, desde_semana),
        },
    }


# Administrador de la clínica: estadísticas y socios atendidos
def _indicador(actual: int, anterior: int) -> dict:
    return {"total": actual, "anterior": anterior, "variacion": variacion(actual, anterior)}


def _recepcionistas(filas: list[dict]) -> list[dict]:
    """
    Con el nombre actual de cada cuenta (el guardado en la atención, si ya no existe). Para que la gráfica se lea,
    van las que más atendieron y el resto se suma en "Otras cuentas".
    """
    nombres = {cuenta.codigo: cuenta.nombre_completo
               for cuenta in Administrador.objects.filter(codigo__in=[fila["codigo"] for fila in filas])}
    lista = [{"nombre": nombres.get(fila["codigo"]) or fila["nombre"] or "Sin nombre", "total": fila["total"]}
             for fila in filas]
    if len(lista) <= MAX_RECEPCIONISTAS:
        return lista
    principales = lista[:MAX_RECEPCIONISTAS - 1]
    return [*principales, {"nombre": "Otras cuentas",
                           "total": sum(fila["total"] for fila in lista[MAX_RECEPCIONISTAS - 1:])}]


def _periodo_con(momento: datetime, hoy: date) -> int | None:
    """7, 30 o 90: el periodo más corto del panel que llega hasta ese momento; None si es más antiguo."""
    dias = (hoy - fechas.fecha_local(momento)).days + 1
    return next((periodo for periodo in PERIODOS_PANEL if dias <= periodo), None)


def panel(cuenta, dias: int) -> dict:
    """Inicio del jefe de la clínica: los últimos `dias` días (hoy incluido) frente a los anteriores."""
    hoy = fechas.hoy()
    clinica_id = cuenta.clinica_id
    primer_dia = hoy - timedelta(days=dias - 1)
    inicio, fin = fechas.inicio_del_dia(primer_dia), fechas.inicio_del_dia(hoy + timedelta(days=1))
    inicio_anterior = fechas.inicio_del_dia(primer_dia - timedelta(days=dias))
    actual = atenciones.totales(clinica_id, inicio, fin)
    anterior = atenciones.totales(clinica_id, inicio_anterior, inicio)
    por_dia = atenciones.por_dia(clinica_id, inicio, fin)
    por_hora = atenciones.por_hora(clinica_id, inicio, fin)
    ultimas = atenciones.atendidas(clinica_id, None, None, limite=ULTIMAS)[0]
    return {
        "dias": dias,
        # El periodo más corto que incluye la última atención: el panel lo abre solo si el elegido sale vacío
        "periodo_con_atenciones": _periodo_con(_utc(ultimas[0]["atendida_en"]), hoy) if ultimas else None,
        "pendientes": atenciones.contar(clinica_id, atenciones.PENDIENTE),
        "atendidas_hoy": atenciones.contar(clinica_id, atenciones.ATENDIDA, fechas.inicio_del_dia(hoy)),
        "atenciones": _indicador(actual["atenciones"], anterior["atenciones"]),
        "socios": _indicador(actual["socios"], anterior["socios"]),
        "por_dia": [{"fecha": dia.isoformat(), "etiqueta": f"{dia.day} {fechas.MESES_CORTOS[dia.month - 1]}",
                     "total": por_dia.get(dia.isoformat(), 0)}
                    for dia in (primer_dia + timedelta(days=indice) for indice in range(dias))],
        # De la primera a la última hora con atenciones, sin huecos
        "por_hora": [{"hora": hora, "etiqueta": f"{hora:02d}:00", "total": por_hora.get(hora, 0)}
                     for hora in range(min(por_hora), max(por_hora) + 1)] if por_hora else [],
        "por_recepcionista": _recepcionistas(atenciones.por_recepcionista(clinica_id, inicio, fin)),
        "ultimas": _filas(ultimas),
        # Socios de cada tarjeta: los que esperan su QR, los atendidos hoy y los atendidos en el periodo
        "personas": {
            "pendientes": _personas(clinica_id, atenciones.PENDIENTE),
            "atendidas_hoy": _personas(clinica_id, atenciones.ATENDIDA, fechas.inicio_del_dia(hoy)),
            "periodo": _personas(clinica_id, atenciones.ATENDIDA, inicio),
        },
    }


def socios_atendidos(cuenta, filtros: dict) -> dict:
    """Un renglón por socio atendido en el rango: cuántas veces vino y cuándo fue la última."""
    desde, hasta = _rango_de(cuenta, filtros)
    por_pagina = filtros.get("por_pagina") or POR_PAGINA
    pagina = filtros.get("pagina", 1)
    filas, total = atenciones.por_socio(cuenta.clinica_id, desde, hasta, _socios_por_dni(filtros.get("dni", "")),
                                        saltar=(pagina - 1) * por_pagina, limite=por_pagina)
    socios_por_id = _socios_por_id(fila["socio_id"] for fila in filas)
    resultados = [{"socio": _socio(socios_por_id.get(fila["socio_id"])), "visitas": fila["visitas"],
                   "ultima_visita": _iso(fila["ultima"])} for fila in filas]
    return _pagina(resultados, total, pagina, por_pagina)


def visitas(cuenta, identificador, filtros: dict) -> dict:
    """Atenciones de un socio en esta clínica (en el rango). Solo de socios que se atendieron aquí."""
    codigo = extraer_codigo(identificador)
    socio = Socio.objects.filter(codigo=codigo).first() if codigo else None
    if socio is None or atenciones.atendidas(cuenta.clinica_id, None, None, [socio.pk], limite=1)[1] == 0:
        raise RecursoNoEncontrado("El socio no tiene atenciones en esta clínica.")
    desde, hasta = _rango_de(cuenta, filtros)
    por_pagina = filtros.get("por_pagina") or POR_PAGINA
    pagina = filtros.get("pagina", 1)
    filas, total = atenciones.atendidas(cuenta.clinica_id, desde, hasta, [socio.pk],
                                        saltar=(pagina - 1) * por_pagina, limite=por_pagina)
    return {"socio": _socio(socio), **_pagina(_filas(filas), total, pagina, por_pagina)}
