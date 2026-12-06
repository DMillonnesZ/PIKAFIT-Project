"""Sedes del gimnasio (HU-010). Colección: sedes."""
from django.db import models
from django.utils import timezone

from core.identificadores import slugificar
from core.models import ConIdentificadorPublico

from sedes.dominio.constantes import DEPARTAMENTOS


class Sede(ConIdentificadorPublico):
    """
    Local del gimnasio. Una sola es la principal: sus administradores tienen acceso a todo el panel.
    Nunca se borra el documento: desactivarla o eliminarla conserva su historial (socios, máquinas, asistencias).
    """

    nombre = models.CharField(max_length=80)
    descripcion = models.CharField(max_length=300, blank=True, default="")
    # Ubicación: dirección legible y el punto marcado en el mapa (para "Ver en el mapa" y clínicas cercanas)
    direccion = models.CharField(max_length=150)
    departamento = models.CharField(max_length=30, choices=[(d, d) for d in DEPARTAMENTOS])
    provincia = models.CharField(max_length=60)
    distrito = models.CharField(max_length=60)
    latitud = models.FloatField(null=True, blank=True)
    longitud = models.FloatField(null=True, blank=True)
    # Contacto
    telefono = models.CharField(max_length=15)
    telefono_secundario = models.CharField(max_length=15, blank=True, default="")
    correo = models.EmailField(blank=True, default="")
    # Configuración
    hora_apertura = models.TimeField()
    hora_cierre = models.TimeField()
    activa = models.BooleanField(default=True)
    principal = models.BooleanField(default=False)
    foto = models.CharField(max_length=100, blank=True, default="")  # nombre del archivo en MEDIA_ROOT/sedes
    eliminada = models.BooleanField(default=False)
    fecha_eliminacion = models.DateTimeField(null=True, blank=True)
    fecha_creacion = models.DateTimeField(default=timezone.now)
    fecha_actualizacion = models.DateTimeField(default=timezone.now)

    objects = models.Manager()

    class Meta:
        db_table = "sedes"
        verbose_name = "sede"
        verbose_name_plural = "sedes"

    def __str__(self):
        return self.nombre

    def armar_slug(self):
        return slugificar(self.nombre)
