"""Cálculos de fechas de las membresías y de los periodos de las estadísticas (siempre con la hora de Lima)."""
import calendar
from datetime import date, datetime, time, timedelta

from django.utils import timezone

MESES_CORTOS = ("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")


def sumar_meses(fecha: date, meses: int) -> date:
    """31/01 + 1 mes → 28/02 (o 29): si el día no existe en el mes destino, se usa el último."""
    indice = fecha.month - 1 + meses
    anio, mes = fecha.year + indice // 12, indice % 12 + 1
    return date(anio, mes, min(fecha.day, calendar.monthrange(anio, mes)[1]))


def fin_por_defecto(inicio: date, cantidad: int, unidad: str = "meses") -> date:
    """Último día de la membresía: 23/11 con 1 mes → 22/12; con 1 día (pase diario) → 23/11."""
    if unidad == "dias":
        return inicio + timedelta(days=cantidad - 1)
    return sumar_meses(inicio, cantidad) - timedelta(days=1)


def texto(fecha: date) -> str:
    return f"{fecha:%d/%m/%Y}"


def hoy() -> date:
    return timezone.localdate()


def inicio_del_dia(fecha: date) -> datetime:
    return timezone.make_aware(datetime.combine(fecha, time.min))


def inicio_de_mes(fecha: date, meses_atras: int = 0) -> date:
    return sumar_meses(fecha.replace(day=1), -meses_atras)


def fecha_local(momento: datetime) -> date:
    return timezone.localtime(momento).date()
