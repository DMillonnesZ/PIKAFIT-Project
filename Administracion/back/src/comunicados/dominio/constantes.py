"""Valores fijos del módulo comunicados (los mismos textos que muestra el panel)."""
from django.db import models


class Tipo(models.TextChoices):
    """Fijo en el código: la app del socio elige el ícono y el color según el tipo."""

    AVISO = "aviso", "Aviso"
    PROMOCION = "promocion", "Promoción"
    EVENTO = "evento", "Evento"
    MANTENIMIENTO = "mantenimiento", "Mantenimiento"


class Estado(models.TextChoices):
    """No se guarda: el back lo calcula con las fechas (ver services.estado_de)."""

    BORRADOR = "borrador", "Borrador"
    PROGRAMADO = "programado", "Programado"
    PUBLICADO = "publicado", "Publicado"
    FINALIZADO = "finalizado", "Finalizado"
    ARCHIVADO = "archivado", "Archivado"


class Accion(models.TextChoices):
    """Qué hacer al guardar desde el formulario."""

    PUBLICAR = "publicar", "Publicar ahora"
    PROGRAMAR = "programar", "Programar"
    BORRADOR = "borrador", "Guardar como borrador"


PERIODOS = (("7", "Últimos 7 días"), ("30", "Últimos 30 días"), ("90", "Últimos 90 días"))
TAMANOS_PAGINA = (10, 20, 50)
LARGO_TITULO = 80
LARGO_MENSAJE = 1000
DIAS_MAXIMOS_PROGRAMACION = 365  # se programa como mucho a un año
DIAS_DEL_MES = 30  # tarjeta "Total comunicados · En el último mes"
CARPETA_FOTOS = "comunicados"
