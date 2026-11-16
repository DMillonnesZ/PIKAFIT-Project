"""
Máquinas de cada sede (HU-014, HU-015 y HU-019). Colección: maquinas.

Contrato con el back del socio (Spring Boot): solo Django escribe; Spring Boot lee. Una máquina está disponible para
el socio y para las rutinas de la IA si "estado" es "operativa", "eliminada" es false y es de la sede del socio
("sede_id"). Su QR lleva "pikafit:maquina:<qr_token>" (HU-033). "categoria_id" y "grupos_ids" (1 a 5) son _id de la
colección opciones_maquina (su "nombre" es lo que se le pasa a la IA); "impacto" es bajo, moderado o alto.
"""
import secrets

from django.db import models
from django.utils import timezone
from django_mongodb_backend.fields import ArrayField, ObjectIdField

from core.identificadores import slugificar
from core.models import ConIdentificadorPublico

from maquinas.dominio.constantes import Estado, Impacto, TipoOpcion


def nuevo_token_qr() -> str:
    return secrets.token_urlsafe(18)


class OpcionMaquina(ConIdentificadorPublico):
    """
    Una categoría o un grupo muscular del catálogo. La administración general los agrega, renombra o desactiva
    desde el panel; una opción desactivada no se ofrece en máquinas nuevas, pero las que ya la tienen la conservan.
    """

    tipo = models.CharField(max_length=15, choices=TipoOpcion.choices)
    nombre = models.CharField(max_length=40)
    clave = models.CharField(max_length=60)  # nombre sin tildes ni mayúsculas: no se repite dentro del tipo
    descripcion = models.CharField(max_length=80, blank=True, default="")
    activa = models.BooleanField(default=True)
    orden = models.PositiveIntegerField(default=0)
    fecha_creacion = models.DateTimeField(default=timezone.now)
    fecha_actualizacion = models.DateTimeField(default=timezone.now)

    objects = models.Manager()

    class Meta:
        db_table = "opciones_maquina"
        verbose_name = "opción de máquina"
        verbose_name_plural = "opciones de máquina"

    def __str__(self):
        return f"{self.get_tipo_display()}: {self.nombre}"

    def armar_slug(self):
        return slugificar(self.nombre)


class Maquina(ConIdentificadorPublico):
    nombre = models.CharField(max_length=80)
    codigo_equipo = models.CharField(max_length=20)  # código de inventario del gimnasio (único entre las vigentes)
    numero_serie = models.CharField(max_length=40)  # del fabricante (único entre las vigentes)
    marca = models.CharField(max_length=60, blank=True, default="")
    categoria_id = ObjectIdField()  # OpcionMaquina de tipo categoría
    grupos_ids = ArrayField(ObjectIdField(), default=list)  # OpcionMaquina de tipo grupo muscular: 1 a 5
    impacto = models.CharField(max_length=10, choices=Impacto.choices, default=Impacto.BAJO)
    sede_id = ObjectIdField()
    estado = models.CharField(max_length=15, choices=Estado.choices, default=Estado.OPERATIVA)
    foto = models.CharField(max_length=60, blank=True, default="")
    qr_token = models.CharField(max_length=40, unique=True, default=nuevo_token_qr)
    eliminada = models.BooleanField(default=False)
    fecha_eliminacion = models.DateTimeField(null=True, blank=True)
    fecha_estado = models.DateTimeField(default=timezone.now)  # desde cuándo está en su estado actual
    fecha_creacion = models.DateTimeField(default=timezone.now)
    fecha_actualizacion = models.DateTimeField(default=timezone.now)

    objects = models.Manager()

    class Meta:
        db_table = "maquinas"
        indexes = [
            # Máquinas de una sede (panel por nombre; app solo las operativas)
            models.Index(fields=["sede_id", "eliminada", "nombre"], name="maquina_sede"),
        ]
        verbose_name = "máquina"
        verbose_name_plural = "máquinas"

    def __str__(self):
        return f"{self.nombre} ({self.codigo_equipo})"

    def armar_slug(self):
        return slugificar(self.nombre)

    @property
    def disponible(self) -> bool:
        return self.estado == Estado.OPERATIVA and not self.eliminada
