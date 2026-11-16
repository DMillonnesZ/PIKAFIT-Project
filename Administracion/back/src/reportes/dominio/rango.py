"""
Rango de fechas de los reportes (hora de Lima): los atajos del panel o uno personalizado, el periodo anterior del
mismo largo (para las variaciones) y los tramos de las gráficas (días, semanas o meses según el largo).
"""
from datetime import date, timedelta
from typing import NamedTuple

from rest_framework.exceptions import ValidationError

from socios.dominio import fechas

from reportes.dominio.constantes import DIAS_MAXIMOS_RANGO, Rango as Clave

DIAS_POR_DIA = 31  # hasta 31 días, un punto por día
DIAS_POR_SEMANA = 120  # hasta ~4 meses, un punto por semana; más, por mes


class Rango(NamedTuple):
    desde: date
    hasta: date  # incluido

    @property
    def dias(self) -> int:
        return (self.hasta - self.desde).days + 1

    @property
    def texto(self) -> str:
        return f"{fechas.texto(self.desde)} – {fechas.texto(self.hasta)}"

    @property
    def anterior(self) -> "Rango":
        """El periodo del mismo largo justo antes (para comparar)."""
        hasta = self.desde - timedelta(days=1)
        return Rango(hasta - timedelta(days=self.dias - 1), hasta)

    def contiene(self, dia: date) -> bool:
        return self.desde <= dia <= self.hasta


def resolver(clave: str, desde: date | None = None, hasta: date | None = None) -> Rango:
    hoy = fechas.hoy()
    if clave == Clave.SIETE_DIAS:
        return Rango(hoy - timedelta(days=6), hoy)
    if clave == Clave.TREINTA_DIAS:
        return Rango(hoy - timedelta(days=29), hoy)
    if clave == Clave.NOVENTA_DIAS:
        return Rango(hoy - timedelta(days=89), hoy)
    if clave == Clave.MES:
        return Rango(hoy.replace(day=1), hoy)
    if clave == Clave.MES_ANTERIOR:
        inicio = fechas.inicio_de_mes(hoy, 1)
        return Rango(inicio, hoy.replace(day=1) - timedelta(days=1))
    if clave == Clave.ANIO:
        return Rango(hoy.replace(month=1, day=1), hoy)
    # Personalizado
    errores = {}
    if desde is None:
        errores["desde"] = ["Elige la fecha de inicio."]
    if hasta is None:
        errores["hasta"] = ["Elige la fecha de fin."]
    if errores:
        raise ValidationError(errores)
    if hasta > hoy:
        raise ValidationError({"hasta": ["La fecha de fin no puede ser posterior a hoy."]})
    if desde > hasta:
        raise ValidationError({"desde": ["La fecha de inicio debe ser anterior a la de fin."]})
    if (hasta - desde).days + 1 > DIAS_MAXIMOS_RANGO:
        raise ValidationError({"desde": ["El rango puede ser de hasta dos años."]})
    return Rango(desde, hasta)


def tramos(rango: Rango) -> list[tuple[date, date, str]]:
    """[(desde, hasta sin incluir, etiqueta)] para las gráficas por fecha."""
    resultado = []
    if rango.dias <= DIAS_POR_DIA:
        dia = rango.desde
        while dia <= rango.hasta:
            resultado.append((dia, dia + timedelta(days=1), f"{dia:%d/%m}"))
            dia += timedelta(days=1)
    elif rango.dias <= DIAS_POR_SEMANA:
        inicio = rango.desde
        while inicio <= rango.hasta:
            fin = min(inicio + timedelta(days=7), rango.hasta + timedelta(days=1))
            resultado.append((inicio, fin, f"{inicio:%d/%m}"))
            inicio = fin
    else:
        inicio = rango.desde
        while inicio <= rango.hasta:
            siguiente = fechas.inicio_de_mes(inicio, -1)
            fin = min(siguiente, rango.hasta + timedelta(days=1))
            resultado.append((inicio, fin, f"{fechas.MESES_CORTOS[inicio.month - 1]} {inicio:%y}"))
            inicio = fin
    return resultado
