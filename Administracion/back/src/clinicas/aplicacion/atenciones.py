"""
Recepción de la clínica: atender al socio que pidió su atención en la app.

1. El socio elige la clínica en la app y pide la atención (la crea el back del socio; vale hasta el final del día).
2. En recepción lo buscan por su DNI entre las pendientes de la clínica y presionan "Generar QR".
3. El socio escanea el QR con la app y el back del socio la marca atendida. La pantalla del panel consulta el estado
   para mostrar "Atención registrada".
El QR dura lo que diga el parámetro "Vigencia del pase médico" y sirve una sola vez; si vence, se genera otro.
Alcance: el personal de una clínica solo ve las atenciones de su clínica. El recepcionista ve el historial de hoy;
el administrador de la clínica, cualquier rango de fechas.
"""
import math
import secrets
from datetime import date, datetime, timedelta, timezone as dt_timezone
from io import BytesIO

import segno
from django.utils import timezone

from core.excepciones import OperacionNoPermitida, RecursoNoEncontrado
from cuenta.dominio.roles import Rol
from parametros.aplicacion import services as parametros
from parametros.dominio.catalogo import CLAVE_PASE_MEDICO_MINUTOS
from socios.aplicacion import services as socios
from socios.dominio import estados, fechas
from socios.persistencia.models import Socio

from clinicas.persistencia import atenciones

PREFIJO_QR = "pikafit:atencion:"  # lo que lleva el QR: la app lo envía al back del socio
POR_PAGINA = 20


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


def _socios_de(filas) -> dict:
    ids = {fila["socio_id"] for fila in filas}
    return {socio.pk: socio for socio in Socio.objects.filter(pk__in=ids)} if ids else {}


def _socio(socio, hoy) -> dict | None:
    if socio is None:
        return None
    return {
        "identificador": socio.identificador,
        "nombre_completo": socio.nombre_completo,
        "dni": socio.dni,
        "plan": socio.plan_nombre,
        "estado_detalle": estados.detalle(socio, hoy, socios.dias_aviso()),
    }


def _fila(atencion: dict, socio, hoy) -> dict:
    qr = atencion.get("qr") or {}
    qr_expira = _utc(qr.get("expira"))
    return {
        "codigo": atencion["codigo"],
        "estado": atencion["estado"],
        "socio": _socio(socio, hoy),
        "creada_en": _iso(atencion.get("creada_en")),
        "vence_en": _iso(atencion.get("vence_en")),
        "atendida_en": _iso(atencion.get("atendida_en")),
        "qr_vigente_hasta": _iso(qr_expira) if qr_expira and qr_expira > timezone.now() else None,
        "atendida_por": qr.get("generado_por_nombre") if atencion["estado"] == atenciones.ATENDIDA else None,
    }


def _filas(lista) -> list[dict]:
    hoy = fechas.hoy()
    socios_por_id = _socios_de(lista)
    return [_fila(atencion, socios_por_id.get(atencion["socio_id"]), hoy) for atencion in lista]


def _obtener(cuenta, codigo) -> dict:
    atencion = atenciones.de_la_clinica(cuenta.clinica_id, (codigo or "").strip().lower())
    if atencion is None:
        raise RecursoNoEncontrado("La atención no existe.")
    return atencion


# Recepción
def pendientes(cuenta, dni: str = "") -> list[dict]:
    """Socios que pidieron su atención hoy en esta clínica (filtro por DNI), en orden de llegada."""
    return _filas(atenciones.pendientes(cuenta.clinica_id, _socios_por_dni(dni)))


def generar_qr(cuenta, codigo) -> dict:
    """QR nuevo para que el socio lo escanee (reemplaza el anterior). SVG listo para mostrar en pantalla."""
    atencion = _obtener(cuenta, codigo)
    if atencion["estado"] != atenciones.PENDIENTE:
        raise OperacionNoPermitida("Esta atención ya está registrada.")
    if _utc(atencion["vence_en"]) <= timezone.now():
        raise OperacionNoPermitida("La solicitud venció. Pide al socio que vuelva a pedir su atención en la app.")
    minutos = parametros.obtener_valor(CLAVE_PASE_MEDICO_MINUTOS)
    expira = timezone.now() + timedelta(minutes=minutos)
    token = secrets.token_urlsafe(32)
    if not atenciones.poner_qr(cuenta.clinica_id, atencion["codigo"], token, expira, cuenta):
        raise OperacionNoPermitida("Esta atención ya no está pendiente.")
    svg = BytesIO()
    segno.make(f"{PREFIJO_QR}{token}", error="m").save(svg, kind="svg", scale=8, border=2, xmldecl=False,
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


def historial(cuenta, filtros: dict) -> dict:
    """Atendidas de la clínica. El recepcionista solo ve las de hoy; el administrador, el rango que elija."""
    hoy = fechas.hoy()
    if cuenta.rol == Rol.RECEPCIONISTA_CLINICA:
        desde, hasta = _limites(hoy, hoy)
    else:
        desde, hasta = _limites(filtros.get("desde"), filtros.get("hasta"))
    por_pagina = filtros.get("por_pagina") or POR_PAGINA
    pagina = filtros.get("pagina", 1)
    filas, total = atenciones.atendidas(cuenta.clinica_id, desde, hasta, _socios_por_dni(filtros.get("dni", "")),
                                        saltar=(pagina - 1) * por_pagina, limite=por_pagina)
    paginas = max(1, math.ceil(total / por_pagina))
    inicio = (pagina - 1) * por_pagina
    return {"resultados": _filas(filas), "total": total, "pagina": pagina, "paginas": paginas,
            "por_pagina": por_pagina, "desde": inicio + 1 if filas else 0, "hasta": inicio + len(filas)}


def resumen(cuenta) -> dict:
    """Tarjetas del Inicio de la clínica: pendientes ahora, atendidas hoy y en los últimos 7 días."""
    hoy = fechas.hoy()
    clinica_id = cuenta.clinica_id
    return {
        "pendientes": atenciones.contar(clinica_id, atenciones.PENDIENTE),
        "atendidas_hoy": atenciones.contar(clinica_id, atenciones.ATENDIDA, fechas.inicio_del_dia(hoy)),
        "atendidas_semana": atenciones.contar(clinica_id, atenciones.ATENDIDA,
                                              fechas.inicio_del_dia(hoy - timedelta(days=6))),
    }
