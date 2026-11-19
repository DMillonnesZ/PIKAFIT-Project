"""Catálogo de planes de membresía (HU-057). Colección: planes."""
from django.db import models
from django.utils import timezone

from core.identificadores import slugificar
from core.models import ConIdentificadorPublico

from planes.dominio import textos


class UnidadDuracion(models.TextChoices):
    DIAS = textos.DIAS, "Días"
    MESES = textos.MESES, "Meses"


class Plan(ConIdentificadorPublico):
    """
    Plan que se asigna al socio al darlo de alta o renovarlo: nombre, duración (en días o meses), precio, beneficios
    y foto.
    Las membresías guardan una copia del nombre, la duración y el precio del momento: cambiar el plan después no
    altera lo ya vendido. Un plan inactivo no se ofrece para membresías nuevas.
    """

    nombre = models.CharField(max_length=60)
    descripcion = models.CharField(max_length=200, blank=True, default="")
    duracion = models.PositiveSmallIntegerField()
    unidad_duracion = models.CharField(max_length=5, choices=UnidadDuracion.choices, default=UnidadDuracion.MESES)
    precio = models.DecimalField(max_digits=8, decimal_places=2)  # en soles
    beneficios = models.JSONField(default=list, blank=True)  # lista de textos: lo que incluye el plan
    foto = models.CharField(max_length=60, blank=True, default="")  # nombre del archivo en MEDIA_ROOT/planes
    activo = models.BooleanField(default=True)
    eliminado = models.BooleanField(default=False)
    fecha_eliminacion = models.DateTimeField(null=True, blank=True)
    fecha_creacion = models.DateTimeField(default=timezone.now)
    fecha_actualizacion = models.DateTimeField(default=timezone.now)

    objects = models.Manager()

    class Meta:
        db_table = "planes"
        verbose_name = "plan"
        verbose_name_plural = "planes"

    def __str__(self):
        return self.nombre

    def armar_slug(self):
        return slugificar(self.nombre)

    @property
    def duracion_texto(self) -> str:
        return textos.duracion(self.duracion, self.unidad_duracion)

    @property
    def periodo_texto(self) -> str:
        return textos.periodo(self.duracion, self.unidad_duracion)

    @property
    def tipo(self) -> tuple[str, str]:
        return textos.tipo(self.duracion, self.unidad_duracion)
