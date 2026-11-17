"""
Asistencias de los socios a las sedes. Colección: asistencias.

El socio muestra su pase QR en la app (lo genera el back del socio en "pases_socio") y el lector de la sede lo lee
en el panel. Una asistencia por socio, sede y día: un segundo pase el mismo día solo avisa que ya está registrada.
Solo se agregan registros.
"""
from django.db import models
from django.utils import timezone
from django_mongodb_backend.fields import ObjectIdField

from core.identificadores import LONGITUD_CODIGO


class Asistencia(models.Model):
    socio_id = ObjectIdField()
    sede_id = ObjectIdField()  # sede donde se leyó el pase (puede no ser la del socio)
    dia = models.DateField()  # día en Lima: la regla de una por día
    fecha = models.DateTimeField(default=timezone.now)
    registrada_por = models.CharField(max_length=LONGITUD_CODIGO)  # cuenta del panel donde está el lector
    registrada_por_nombre = models.CharField(max_length=170)

    objects = models.Manager()

    class Meta:
        db_table = "asistencias"
        ordering = ["-fecha"]
        constraints = [models.UniqueConstraint(fields=["socio_id", "sede_id", "dia"], name="asistencia_por_dia")]
        indexes = [
            # Asistencias del día de una sede (pantalla del lector) y por rango (reportes)
            models.Index(fields=["sede_id", "-fecha"], name="asistencia_sede_fecha"),
            models.Index(fields=["-fecha"], name="asistencia_fecha"),
            # Historial del socio
            models.Index(fields=["socio_id", "-fecha"], name="asistencia_socio_fecha"),
        ]
        verbose_name = "asistencia"
        verbose_name_plural = "asistencias"

    def __str__(self):
        return f"{self.socio_id} en {self.sede_id} el {self.dia:%d/%m/%Y}"
