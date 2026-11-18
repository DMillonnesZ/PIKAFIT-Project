"""Valores fijos de las asistencias."""
from django.db import models

# Lo que lleva el QR del pase (lo arma el back del socio): "pikafit:pase:<token>"
PREFIJO_PASE = "pikafit:pase:"
POR_PAGINA = 20
TAMANOS_PAGINA = (10, 20, 50)

# Después del ingreso, una lectura antes de este tiempo se toma como repetida (no como salida)
MINUTOS_MINIMOS_SALIDA = 5


class Metodo(models.TextChoices):
    QR = "qr", "QR"
    MANUAL = "manual", "Manual"  # por DNI, cuando el socio no puede mostrar su pase


class Tipo(models.TextChoices):
    INGRESO = "ingreso", "Ingreso"
    SALIDA = "salida", "Salida"


# Atajos del historial (además de los de los reportes)
HOY = "hoy"
AYER = "ayer"
