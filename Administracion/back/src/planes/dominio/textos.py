"""Textos de los planes que se muestran tal cual en el panel (el front no arma importes, duraciones ni tipos)."""
from decimal import Decimal

DIAS = "dias"
MESES = "meses"

# Tipo de plan según su duración en meses (el resto de duraciones en meses es "Por meses")
TIPOS_EN_MESES = {1: ("mensual", "Mensual"), 2: ("bimestral", "Bimestral"), 3: ("trimestral", "Trimestral"),
                  6: ("semestral", "Semestral"), 12: ("anual", "Anual")}
TIPOS = (
    ("diario", "Pase diario"), ("por_dias", "Por días"), *TIPOS_EN_MESES.values(), ("por_meses", "Por meses"),
)


def duracion(cantidad: int, unidad: str = MESES) -> str:
    """1 día, 15 días, 1 mes, 3 meses, 1 año, 18 meses, 2 años."""
    if unidad == DIAS:
        return f"{cantidad} {'día' if cantidad == 1 else 'días'}"
    if cantidad % 12 == 0:
        anios = cantidad // 12
        return f"{anios} {'año' if anios == 1 else 'años'}"
    return f"{cantidad} {'mes' if cantidad == 1 else 'meses'}"


def periodo(cantidad: int, unidad: str = MESES) -> str:
    """Lo que va tras el precio: "S/ 139.00 / mes", "/ día", "/ 3 meses", "/ año"."""
    if cantidad == 1:
        return "día" if unidad == DIAS else "mes"
    if unidad == MESES and cantidad == 12:
        return "año"
    return duracion(cantidad, unidad)


def tipo(cantidad: int, unidad: str = MESES) -> tuple[str, str]:
    """(código, texto): (diario, Pase diario), (mensual, Mensual), (por_meses, Por meses)…"""
    if unidad == DIAS:
        return ("diario", "Pase diario") if cantidad == 1 else ("por_dias", "Por días")
    return TIPOS_EN_MESES.get(cantidad, ("por_meses", "Por meses"))


def soles(monto: Decimal | int | float) -> str:
    """1234.5 → "S/ 1,234.50" (formato habitual en el Perú)."""
    return f"S/ {Decimal(monto):,.2f}"
