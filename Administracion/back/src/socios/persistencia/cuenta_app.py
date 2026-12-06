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


def estados_de(socios) -> dict:
    """
    socio_id → {"estado", "estado_texto", "codigo_vence", "activada"} con dos consultas para toda la página.

    Una cuenta activada con un correo que ya no es el del socio (el panel se lo cambió) cuenta como "sin código": no
    puede entrar hasta activarla de nuevo con el código que le llega al correo nuevo.
    """
    correos = {socio.pk: socio.correo for socio in socios}
    if not correos:
        return {}
    ahora = timezone.now()
    cuentas = {
        cuenta["socio_id"]: cuenta
        for cuenta in connection.database["cuentas_socio"].find(
            {"socio_id": {"$in": list(correos)}},
            {"socio_id": 1, "estado": 1, "codigo": 1, "activada_en": 1, "correo": 1},
        )
    }
    enviando = set(
        SolicitudCodigoSocio.objects.filter(socio_id__in=list(correos), atendida_en__isnull=True)
        .values_list("socio_id", flat=True)
    )
    resultado = {}
    for socio_id, correo in correos.items():
        cuenta = cuentas.get(socio_id)
        codigo = (cuenta or {}).get("codigo") or {}
        vence = _utc(codigo.get("vence_en")) if codigo.get("proposito") == "ACTIVACION" else None
        # Sin correo guardado (cuentas antiguas) se da por vigente, como en el back de Usuario
        correo_vigente = not (cuenta or {}).get("correo") or cuenta["correo"] == correo
        if socio_id in enviando:
            estado = EstadoCuenta.ENVIANDO
        elif cuenta and cuenta.get("estado") == "ACTIVA" and correo_vigente:
            estado = EstadoCuenta.ACTIVA
        elif cuenta is None or cuenta.get("estado") == "ACTIVA":
            estado = EstadoCuenta.SIN_CODIGO
        elif vence and vence > ahora:
            estado = EstadoCuenta.PENDIENTE
        else:
            estado = EstadoCuenta.CODIGO_VENCIDO
        resultado[socio_id] = {
            "estado": estado,
            "estado_texto": TEXTOS[estado],
            "codigo_vence": vence if estado == EstadoCuenta.PENDIENTE else None,
            "activada": _utc((cuenta or {}).get("activada_en")) if estado == EstadoCuenta.ACTIVA else None,
        }
    return resultado


def estado_de(socio) -> dict:
    return estados_de([socio])[socio.pk]


def solicitar_codigo(socio, motivo, cuenta) -> SolicitudCodigoSocio:
    return SolicitudCodigoSocio.objects.create(socio_id=socio.pk, motivo=motivo, solicitada_por=cuenta.codigo)
