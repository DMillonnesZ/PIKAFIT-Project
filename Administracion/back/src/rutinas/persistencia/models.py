"""
Catálogo de rutinas de todas las sedes. Colección: rutinas.

Contrato con el back del socio (Spring Boot): solo Django escribe; Spring Boot lee. Una rutina está publicada si
"eliminada" es false. "objetivo" y "nivel" son los códigos de rutinas/dominio/constantes.py. Cada ejercicio va ligado
a una máquina de la sede de la rutina ("maquina_id" es el _id en maquinas) y su "medio" es el archivo que se sirve en
/api/v1/archivos/rutinas/<medio> ("medio_tipo": foto, gif o video). "portada" es la foto, GIF o video de la rutina (vacío: se usa el
del primer ejercicio que tenga).
"""
from django.db import models
from django.utils import timezone
from django_mongodb_backend.fields import EmbeddedModelArrayField, ObjectIdField
from django_mongodb_backend.models import EmbeddedModel

from core.identificadores import slugificar
from core.models import ConIdentificadorPublico
from rutinas.dominio.constantes import Nivel, Objetivo, TipoMedio


class Ejercicio(EmbeddedModel):
    clave = models.CharField(max_length=16)  # fija: identifica al ejercicio dentro de la rutina
    nombre = models.CharField(max_length=60)
    maquina_id = ObjectIdField()
    series = models.PositiveSmallIntegerField(default=3)
    repeticiones = models.CharField(max_length=12)  # "12", "8-10" o "30 s"
    descanso_segundos = models.PositiveSmallIntegerField(default=60)
    medio = models.CharField(max_length=60, blank=True, default="")
    medio_tipo = models.CharField(max_length=5, choices=TipoMedio.choices, blank=True, default="")
    # Video que se está generando con IA: el pedido en el servicio externo y desde cuándo
    generacion_id = models.CharField(max_length=80, blank=True, default="")
    generacion_desde = models.DateTimeField(null=True, blank=True)
    generacion_error = models.CharField(max_length=120, blank=True, default="")


class Rutina(ConIdentificadorPublico):
    nombre = models.CharField(max_length=80)
    descripcion = models.CharField(max_length=240, blank=True, default="")
    objetivo = models.CharField(max_length=15, choices=Objetivo.choices)
    nivel = models.CharField(max_length=15, choices=Nivel.choices)
    duracion_minutos = models.PositiveSmallIntegerField()
    sede_id = ObjectIdField()
    ejercicios = EmbeddedModelArrayField(Ejercicio, default=list)
    # Foto, GIF o video propio de la rutina (si no tiene, la portada es el primero de sus ejercicios) y su video con IA
    portada = models.CharField(max_length=60, blank=True, default="")
    portada_tipo = models.CharField(max_length=5, choices=TipoMedio.choices, blank=True, default="")
    portada_generacion_id = models.CharField(max_length=80, blank=True, default="")
    portada_generacion_desde = models.DateTimeField(null=True, blank=True)
    portada_generacion_error = models.CharField(max_length=120, blank=True, default="")
    destacada = models.BooleanField(default=False)  # verificada por la gerencia general
    creada_por = ObjectIdField()  # cuenta que la subió ("Mis rutinas")
    eliminada = models.BooleanField(default=False)
    fecha_creacion = models.DateTimeField(default=timezone.now)
    fecha_actualizacion = models.DateTimeField(default=timezone.now)

    objects = models.Manager()

    class Meta:
        db_table = "rutinas"
        indexes = [
            models.Index(fields=["eliminada", "destacada", "fecha_creacion"], name="rutina_catalogo"),
            models.Index(fields=["sede_id", "eliminada"], name="rutina_sede"),
        ]
        verbose_name = "rutina"
        verbose_name_plural = "rutinas"

    def __str__(self):
        return self.nombre

    def armar_slug(self):
        return slugificar(self.nombre)
