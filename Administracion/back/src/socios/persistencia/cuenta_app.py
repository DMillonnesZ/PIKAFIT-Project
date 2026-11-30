"""
Estado de la cuenta del socio en PikaFit, web y app (la maneja el back de Usuario, Spring Boot).

El panel no maneja contraseñas ni códigos de socios: los guarda Spring en "cuentas_socio" y aquí solo se leen para
mostrar si el socio ya activó su cuenta. Para enviar un código, el panel deja una solicitud en
"solicitudes_codigo_socio" que Spring atiende en segundos.
"""
from datetime import datetime, timezone as dt_timezone

from django.db import connection
from django.utils import timezone

from socios.persistencia.models import SolicitudCodigoSocio


class EstadoCuenta:
    ACTIVA = "activa"
    PENDIENTE = "pendiente"  # tiene un código vigente
    CODIGO_VENCIDO = "codigo_vencido"  # el código venció o agotó los intentos: hay que reenviarlo
    ENVIANDO = "enviando"  # hay una solicitud que Spring aún no atiende
    SIN_CODIGO = "sin_codigo"  # socios registrados antes de esta función: nunca recibieron código


TEXTOS = {
    EstadoCuenta.ACTIVA: "Cuenta activada",
    EstadoCuenta.PENDIENTE: "Pendiente de activar",
    EstadoCuenta.CODIGO_VENCIDO: "Código vencido",
    EstadoCuenta.ENVIANDO: "Enviando código",
    EstadoCuenta.SIN_CODIGO: "Sin código",
}


def _utc(valor):
    """Las fechas que escribe Spring llegan sin zona: son UTC."""
    if isinstance(valor, datetime) and timezone.is_naive(valor):
        return valor.replace(tzinfo=dt_timezone.utc)
    return valor


def estados_de(socios_ids) -> dict:
    """socio_id → {"estado", "estado_texto", "codigo_vence", "activada"} con dos consultas para toda la página."""
    socios_ids = list(socios_ids)
    if not socios_ids:
        return {}
    ahora = timezone.now()
    cuentas = {
        cuenta["socio_id"]: cuenta
        for cuenta in connection.database["cuentas_socio"].find(
            {"socio_id": {"$in": socios_ids}},
            {"socio_id": 1, "estado": 1, "codigo": 1, "activada_en": 1},
        )
    }
    enviando = set(
        SolicitudCodigoSocio.objects.filter(socio_id__in=socios_ids, atendida_en__isnull=True)
        .values_list("socio_id", flat=True)
    )
    resultado = {}
    for socio_id in socios_ids:
        cuenta = cuentas.get(socio_id)
        codigo = (cuenta or {}).get("codigo") or {}
        vence = _utc(codigo.get("vence_en")) if codigo.get("proposito") == "ACTIVACION" else None
        if cuenta and cuenta.get("estado") == "ACTIVA":
            estado = EstadoCuenta.ACTIVA
        elif socio_id in enviando:
            estado = EstadoCuenta.ENVIANDO
        elif cuenta is None:
            estado = EstadoCuenta.SIN_CODIGO
        elif vence and vence > ahora:
            estado = EstadoCuenta.PENDIENTE
        else:
            estado = EstadoCuenta.CODIGO_VENCIDO
        resultado[socio_id] = {
            "estado": estado,
            "estado_texto": TEXTOS[estado],
            "codigo_vence": vence if estado == EstadoCuenta.PENDIENTE else None,
            "activada": _utc((cuenta or {}).get("activada_en")),
        }
    return resultado


def estado_de(socio_id) -> dict:
    return estados_de([socio_id])[socio_id]


def solicitar_codigo(socio, motivo, cuenta) -> SolicitudCodigoSocio:
    return SolicitudCodigoSocio.objects.create(socio_id=socio.pk, motivo=motivo, solicitada_por=cuenta.codigo)
