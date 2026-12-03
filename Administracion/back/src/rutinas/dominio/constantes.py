"""Valores fijos del catálogo de rutinas (tienen lógica atada: filtros, clasificación y la app del socio)."""
from django.db import models


class Objetivo(models.TextChoices):
    """Para qué sirve la rutina. La clasificación la compara con el objetivo del socio."""

    PERDIDA_GRASA = "perdida_grasa", "Pérdida de grasa"
    HIPERTROFIA = "hipertrofia", "Hipertrofia"
    MOVILIDAD = "movilidad", "Movilidad"
    REHABILITACION = "rehabilitacion", "Rehabilitación"
    FUERZA = "fuerza", "Fuerza"


class Nivel(models.TextChoices):
    PRINCIPIANTE = "principiante", "Principiante"
    INTERMEDIO = "intermedio", "Intermedio"
    AVANZADO = "avanzado", "Avanzado"


class TipoMedio(models.TextChoices):
    """La foto y el GIF se muestran como imagen; el video (subido o generado con IA) se reproduce en bucle y sin sonido."""

    GIF = "gif", "GIF"
    VIDEO = "video", "Video"
    FOTO = "foto", "Foto"


# Atajos de la barra de filtros: los objetivos y, al final, dos niveles
ATAJOS_NIVEL = (("principiante", "Principiantes"), ("avanzado", "Avanzados"))

CARPETA_MEDIOS = "rutinas"
TAMANOS_PAGINA = (6, 12, 24)
MAXIMO_EJERCICIOS = 12
MAXIMO_MEDIO_MB = 15  # foto, GIF o video corto de la portada o de un ejercicio
DURACION_MINIMA, DURACION_MAXIMA = 5, 180  # minutos
SERIES_MAXIMAS = 10
DESCANSO_MAXIMO = 300  # segundos
