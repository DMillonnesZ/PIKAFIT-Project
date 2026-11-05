"""
Socios y sus membresías (HU-057). Colecciones: socios y membresias.

Contrato con el back del socio (Spring Boot, HU-002 y HU-003): solo Django escribe en estas colecciones; Spring Boot
las lee. El socio entra a la app con "dni" + "correo" (cuenta de Google) si "activo" es true, y puede usar las
funciones restringidas mientras la fecha de hoy esté entre "fecha_inicio" y "fecha_fin" (membresía actual). Al vencer,
la cuenta sigue activa y solo se restringen funciones (HU-003).
"""
from django.db import models
from django.utils import timezone
from django_mongodb_backend.fields import ObjectIdField

from core.identificadores import LONGITUD_CODIGO, primera_palabra, slugificar
from core.models import ConIdentificadorPublico
from planes import textos


class Socio(ConIdentificadorPublico):
    nombres = models.CharField(max_length=80)
    apellidos = models.CharField(max_length=80)
    dni = models.CharField(max_length=8, unique=True)
    correo = models.EmailField(unique=True)  # cuenta de Google con la que inicia sesión en la app (HU-002)
    telefono = models.CharField(max_length=15, blank=True, default="")
    sede_id = ObjectIdField()  # referencia a "sedes": la sede en la que se inscribió
    activo = models.BooleanField(default=True)  # desactivado: no puede iniciar sesión en la app
    # Membresía actual (copia de la última de "membresias"): la lee Spring Boot en cada solicitud restringida
    plan_id = ObjectIdField()
    plan_nombre = models.CharField(max_length=60)
    fecha_inicio = models.DateField()
    fecha_fin = models.DateField()
    fecha_creacion = models.DateTimeField(default=timezone.now)  # fecha de alta
    fecha_actualizacion = models.DateTimeField(default=timezone.now)

    objects = models.Manager()

    class Meta:
        db_table = "socios"
        verbose_name = "socio"
        verbose_name_plural = "socios"

    def __str__(self):
        return self.nombre_completo

    @property
    def nombre_completo(self) -> str:
        return f"{self.nombres} {self.apellidos}"

    def armar_slug(self):
        return slugificar(primera_palabra(self.nombres), primera_palabra(self.apellidos))


class TipoMembresia(models.TextChoices):
    ALTA = "alta", "Alta"
    RENOVACION = "renovacion", "Renovación"


class Membresia(models.Model):
    """
    Cada plan vendido a un socio: el historial de sus membresías y la base de los ingresos.
    Guarda una copia del plan (nombre, duración y precio) y de quién la registró: no cambia aunque cambien después.
    """

    socio_id = ObjectIdField()
    sede_id = ObjectIdField()  # sede del socio al registrarla (los ingresos se cuentan por sede)
    plan_id = ObjectIdField()
    plan_nombre = models.CharField(max_length=60)
    duracion = models.PositiveSmallIntegerField()
    unidad_duracion = models.CharField(max_length=5, default=textos.MESES)  # "dias" o "meses"
    precio = models.DecimalField(max_digits=8, decimal_places=2)
    fecha_inicio = models.DateField()
    fecha_fin = models.DateField()
    tipo = models.CharField(max_length=12, choices=TipoMembresia.choices)
    registrada_por = models.CharField(max_length=LONGITUD_CODIGO)
    registrada_por_nombre = models.CharField(max_length=170)
    fecha_registro = models.DateTimeField(default=timezone.now)

    objects = models.Manager()

    class Meta:
        db_table = "membresias"
        ordering = ["-fecha_inicio"]
        verbose_name = "membresía"
        verbose_name_plural = "membresías"

    def __str__(self):
        return f"{self.plan_nombre} {self.fecha_inicio:%d/%m/%Y} – {self.fecha_fin:%d/%m/%Y}"

    @property
    def precio_texto(self) -> str:
        return textos.soles(self.precio)

    @property
    def duracion_texto(self) -> str:
        return textos.duracion(self.duracion, self.unidad_duracion)
