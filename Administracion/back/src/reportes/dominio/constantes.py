"""Valores fijos del módulo reportes (los mismos textos que muestra el panel)."""
from django.db import models


class Tipo(models.TextChoices):
    RESUMEN = "resumen", "Resumen"
    SOCIOS = "socios", "Socios"
    VENTAS = "ventas", "Ventas"
    ASISTENCIAS = "asistencias", "Asistencias"
    ACTIVIDAD = "actividad", "Actividad"
    PERSONAL = "personal", "Personal"
    INSTALACIONES = "instalaciones", "Instalaciones"


# Actividad y Personal son de toda la empresa: solo los ve la administración general (como en Inicio y Personal)
SOLO_GENERAL = {Tipo.ACTIVIDAD, Tipo.PERSONAL}

NOMBRES_REPORTE = {
    Tipo.RESUMEN: "Resumen del gimnasio",
    Tipo.SOCIOS: "Reporte de socios",
    Tipo.VENTAS: "Reporte de ventas",
    Tipo.ASISTENCIAS: "Reporte de asistencias",
    Tipo.ACTIVIDAD: "Reporte de actividad",
    Tipo.PERSONAL: "Reporte de personal",
    Tipo.INSTALACIONES: "Reporte de instalaciones",
}


class Formato(models.TextChoices):
    EXCEL = "xlsx", "Excel"
    PDF = "pdf", "PDF"


class Rango(models.TextChoices):
    SIETE_DIAS = "7_dias", "Últimos 7 días"
    TREINTA_DIAS = "30_dias", "Últimos 30 días"
    NOVENTA_DIAS = "90_dias", "Últimos 90 días"
    MES = "mes", "Este mes"
    MES_ANTERIOR = "mes_anterior", "Mes anterior"
    ANIO = "anio", "Este año"
    PERSONALIZADO = "personalizado", "Personalizado"


DIAS_MAXIMOS_RANGO = 731  # personalizado: hasta dos años
TAMANOS_PAGINA = (10, 20, 50)
TAMANOS_DESCARGAS = (5, 10, 20)
CARPETA_ARCHIVOS = "reportes"  # dentro de MEDIA_ROOT; no se sirve en público: se baja con la sesión
TOP_PLANES = 4  # la dona muestra los 4 planes más vendidos y "Otros"
