"""
Estado del socio que se muestra en el panel. Se calcula con la cuenta y las fechas de la membresía actual, nunca se
guarda: así cambia solo cuando pasa el día y se puede filtrar con una consulta.
"""
from datetime import date, timedelta

from django.db.models import Q, TextChoices

from socios.dominio import fechas


class Estado(TextChoices):
    VIGENTE = "vigente", "Activo"
    POR_VENCER = "por_vencer", "Por vencer"
    VENCIDA = "vencida", "Vencido"
    POR_INICIAR = "por_iniciar", "Por iniciar"
    INACTIVO = "inactivo", "Inactivo"  # cuenta desactivada: no entra (web ni app)


def de(socio, hoy: date, dias_aviso: int) -> Estado:
    if not socio.activo:
        return Estado.INACTIVO
    if socio.fecha_inicio > hoy:
        return Estado.POR_INICIAR
    if socio.fecha_fin < hoy:
        return Estado.VENCIDA
    if socio.fecha_fin <= hoy + timedelta(days=dias_aviso):
        return Estado.POR_VENCER
    return Estado.VIGENTE


def filtro(estado: str, hoy: date, dias_aviso: int) -> Q:
    """La misma regla que de(), como condición de la consulta."""
    limite_aviso = hoy + timedelta(days=dias_aviso)
    en_curso = Q(activo=True, fecha_inicio__lte=hoy, fecha_fin__gte=hoy)
    return {
        Estado.INACTIVO: Q(activo=False),
        Estado.POR_INICIAR: Q(activo=True, fecha_inicio__gt=hoy),
        Estado.VENCIDA: Q(activo=True, fecha_fin__lt=hoy),
        Estado.POR_VENCER: en_curso & Q(fecha_fin__lte=limite_aviso),
        Estado.VIGENTE: en_curso & Q(fecha_fin__gt=limite_aviso),
    }[Estado(estado)]


def detalle(socio, hoy: date, dias_aviso: int) -> str:
    """Línea corta bajo el estado: "Vence en 5 días", "Venció el 10/11/2026", "Inicia el 01/12/2026"."""
    estado = de(socio, hoy, dias_aviso)
    if estado == Estado.INACTIVO:
        return "Cuenta desactivada: no puede entrar a PikaFit."
    if estado == Estado.POR_INICIAR:
        return f"Inicia el {fechas.texto(socio.fecha_inicio)}"
    if estado == Estado.VENCIDA:
        return f"Venció el {fechas.texto(socio.fecha_fin)}"
    dias = (socio.fecha_fin - hoy).days
    if dias == 0:
        return "Vence hoy"
    if dias == 1:
        return "Vence mañana"
    if estado == Estado.POR_VENCER:
        return f"Vence en {dias} días"
    return f"Vigente hasta el {fechas.texto(socio.fecha_fin)}"


# Asistencia: "sin asistir" si su última asistencia (o su alta, si nunca vino) tiene más de N días (parámetro
# "Inactividad del socio"). Es aparte del estado: un socio vigente puede llevar semanas sin venir.
def sin_asistir(socio, hoy: date, dias_inactividad: int) -> bool:
    referencia = socio.ultima_asistencia or socio.fecha_creacion
    return fechas.fecha_local(referencia) < hoy - timedelta(days=dias_inactividad)


def filtro_sin_asistir(hoy: date, dias_inactividad: int) -> Q:
    limite = fechas.inicio_del_dia(hoy - timedelta(days=dias_inactividad))
    return Q(ultima_asistencia__lt=limite) | Q(ultima_asistencia__isnull=True, fecha_creacion__lt=limite)


def detalle_asistencia(socio, hoy: date) -> str:
    """"Vino hoy", "Vino ayer", "Vino hace 5 días" o "Aún no registra asistencias"."""
    if socio.ultima_asistencia is None:
        return "Aún no registra asistencias"
    dias = (hoy - fechas.fecha_local(socio.ultima_asistencia)).days
    if dias <= 0:
        return "Vino hoy"
    if dias == 1:
        return "Vino ayer"
    return f"Vino hace {dias} días"
