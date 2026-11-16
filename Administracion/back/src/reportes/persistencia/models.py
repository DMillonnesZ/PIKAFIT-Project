"""Cada reporte descargado: sus datos y la copia del archivo (MEDIA_ROOT/reportes), para volver a bajarlo igual."""
from django.db import models
from django.utils import timezone
from django_mongodb_backend.fields import ObjectIdField

from core.identificadores import slugificar
from core.models import ConIdentificadorPublico

from reportes.dominio.constantes import Formato, Tipo


class ReporteGenerado(ConIdentificadorPublico):
    tipo = models.CharField(max_length=15, choices=Tipo.choices)
    formato = models.CharField(max_length=4, choices=Formato.choices)
    nombre = models.CharField(max_length=80)  # "Reporte de ventas"
    desde = models.DateField(null=True, blank=True)  # vacías: estado actual (instalaciones)
    hasta = models.DateField(null=True, blank=True)
    sede_id = ObjectIdField(null=True, blank=True)  # null: todas las sedes
    sede_nombre = models.CharField(max_length=80)  # copia para la lista, aunque la sede cambie
    archivo = models.CharField(max_length=60)
    tamano = models.PositiveIntegerField(default=0)  # bytes
    generado_por = models.CharField(max_length=15)  # código de la cuenta
    generado_por_nombre = models.CharField(max_length=170)
    fecha = models.DateTimeField(default=timezone.now)

    objects = models.Manager()

    class Meta:
        db_table = "reportes_generados"
        indexes = [
            # Reportes generados de una sede, los más recientes primero
            models.Index(fields=["sede_id", "-fecha"], name="reporte_sede_recientes"),
        ]
        verbose_name = "reporte generado"
        verbose_name_plural = "reportes generados"

    def __str__(self):
        return self.nombre

    def armar_slug(self):
        return slugificar(self.nombre)
