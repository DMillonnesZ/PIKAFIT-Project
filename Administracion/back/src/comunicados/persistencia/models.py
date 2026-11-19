"""
Comunicado del gimnasio para los socios. Colección: comunicados.

Contrato con el back del socio (Spring Boot): solo Django escribe, salvo "notificacion_enviada". La app muestra un
comunicado si "borrador" y "archivado" son false, "fecha_publicacion" ya pasó, "visible_hasta" es null o aún no
llega, y "sede_id" es null (todas las sedes) o la sede del socio. Si "notificar" es true y "notificacion_enviada"
false, Spring Boot envía el push al publicarse y marca "notificacion_enviada" en true (el único campo que escribe).
"""
from django.db import models
from django.utils import timezone
from django_mongodb_backend.fields import ObjectIdField

from core.identificadores import slugificar
from core.models import ConIdentificadorPublico

from comunicados.dominio.constantes import LARGO_MENSAJE, LARGO_TITULO, Tipo


class Comunicado(ConIdentificadorPublico):
    titulo = models.CharField(max_length=LARGO_TITULO)
    mensaje = models.TextField(max_length=LARGO_MENSAJE)
    tipo = models.CharField(max_length=15, choices=Tipo.choices, default=Tipo.AVISO)
    foto = models.CharField(max_length=60, blank=True, default="")  # archivo en MEDIA_ROOT/comunicados
    sede_id = ObjectIdField(null=True, blank=True)  # null: todas las sedes
    borrador = models.BooleanField(default=True)
    fecha_publicacion = models.DateTimeField(null=True, blank=True)  # futura: programado
    visible_hasta = models.DateTimeField(null=True, blank=True)  # null: sin fecha de fin
    archivado = models.BooleanField(default=False)
    fecha_archivo = models.DateTimeField(null=True, blank=True)
    notificar = models.BooleanField(default=False)  # push al celular al publicarse
    notificacion_enviada = models.BooleanField(default=False)  # la marca Spring Boot
    autor_id = ObjectIdField()
    fecha_creacion = models.DateTimeField(default=timezone.now)
    fecha_actualizacion = models.DateTimeField(default=timezone.now)

    objects = models.Manager()

    class Meta:
        db_table = "comunicados"
        indexes = [
            # Lista del panel por sede, los más recientes primero
            models.Index(fields=["sede_id", "-fecha_creacion"], name="comunicado_sede_recientes"),
            # Publicados que ve el socio (app) y los recientes del panel
            models.Index(fields=["borrador", "archivado", "sede_id", "-fecha_publicacion"],
                         name="comunicado_publicados"),
        ]
        verbose_name = "comunicado"
        verbose_name_plural = "comunicados"

    def __str__(self):
        return self.titulo

    def armar_slug(self):
        return slugificar(self.titulo)
