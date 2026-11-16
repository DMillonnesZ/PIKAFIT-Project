"""Clínicas afiliadas al gimnasio (HU-010). Colección: clinicas."""
from django.db import models
from django.utils import timezone

from core.identificadores import slugificar
from core.models import ConIdentificadorPublico
from sedes.dominio.constantes import DEPARTAMENTOS


class Clinica(ConIdentificadorPublico):
    """
    Clínica afiliada donde el socio hace su chequeo general. Es de toda la empresa (todas las sedes la ofrecen).
    Nunca se borra el documento: desactivarla o eliminarla conserva su historial y el de su personal.
    """

    nombre = models.CharField(max_length=100)
    ruc = models.CharField(max_length=11)
    descripcion = models.CharField(max_length=300, blank=True, default="")
    # Ubicación (la app del socio abre la ruta en Google Maps con el punto)
    direccion = models.CharField(max_length=150)
    departamento = models.CharField(max_length=30, choices=[(d, d) for d in DEPARTAMENTOS])
    provincia = models.CharField(max_length=60)
    distrito = models.CharField(max_length=60)
    latitud = models.FloatField(null=True, blank=True)
    longitud = models.FloatField(null=True, blank=True)
    # Contacto
    telefono = models.CharField(max_length=15)
    correo = models.EmailField(blank=True, default="")
    # Horario por día: [{"dia": "lunes", "abierto": true, "apertura": "08:00", "cierre": "18:00"}, ...] (7 días)
    horario = models.JSONField(default=list)
    # Guía del chequeo general: requisitos en el orden en que se muestran al socio
    requisitos = models.JSONField(default=list, blank=True)
    activa = models.BooleanField(default=True)
    foto = models.CharField(max_length=100, blank=True, default="")  # nombre del archivo en MEDIA_ROOT/clinicas
    eliminada = models.BooleanField(default=False)
    fecha_eliminacion = models.DateTimeField(null=True, blank=True)
    fecha_creacion = models.DateTimeField(default=timezone.now)
    fecha_actualizacion = models.DateTimeField(default=timezone.now)

    objects = models.Manager()

    class Meta:
        db_table = "clinicas"
        verbose_name = "clínica"
        verbose_name_plural = "clínicas"

    def __str__(self):
        return self.nombre

    def armar_slug(self):
        return slugificar(self.nombre)
