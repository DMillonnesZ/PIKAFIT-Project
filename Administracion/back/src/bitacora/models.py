"""
Bitácora de auditoría (RNF-10). Colección: bitacora.

Solo se agregan registros: el modelo impide editarlos y eliminarlos (CA-008.2). Esta HU-060 la usa para los
cambios de parámetros; la HU-008 agrega la consulta con filtros y los demás eventos (altas, roles, estados).
"""
from django.db import models
from django.utils import timezone

from core.identificadores import LONGITUD_CODIGO


class TipoEvento(models.TextChoices):
    CAMBIO_PARAMETRO = "cambio_parametro", "Cambio de parámetro"


class BitacoraInalterable(Exception):
    """Se intentó editar o eliminar un registro de la bitácora."""


class RegistroBitacora(models.Model):
    fecha = models.DateTimeField(default=timezone.now)
    tipo = models.CharField(max_length=40, choices=TipoEvento.choices)
    # Quién lo hizo: código público fijo y una copia del nombre de ese momento (aunque después cambie)
    realizado_por = models.CharField(max_length=LONGITUD_CODIGO)
    realizado_por_nombre = models.CharField(max_length=170)
    # Qué se afectó: la clave del parámetro o, en la HU-008, el código de la cuenta
    afectado = models.CharField(max_length=100)
    valor_anterior = models.CharField(max_length=200, blank=True)
    valor_nuevo = models.CharField(max_length=200)
    id_solicitud = models.CharField(max_length=20, blank=True)  # enlaza el registro con el log de esa petición

    objects = models.Manager()

    class Meta:
        db_table = "bitacora"
        ordering = ["-fecha"]
        verbose_name = "registro de bitácora"
        verbose_name_plural = "registros de bitácora"

    def __str__(self):
        return f"{self.fecha:%Y-%m-%d %H:%M} {self.tipo} {self.afectado}"

    def save(self, *args, **kwargs):
        if self.pk is not None:
            raise BitacoraInalterable("Los registros de la bitácora no se pueden editar.")
        super().save(*args, **kwargs)

    def delete(self, *args, **kwargs):
        raise BitacoraInalterable("Los registros de la bitácora no se pueden eliminar.")
