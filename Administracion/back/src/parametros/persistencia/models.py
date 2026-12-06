from django.db import models

from core.identificadores import LONGITUD_CODIGO


class Parametro(models.Model):
    """
    Valor que el administrador cambió de un parámetro del catálogo (parametros.catalogo). Colección: parametros.

    Si un parámetro no tiene documento, rige su valor por defecto. El rango y el texto no se guardan aquí.
    """

    clave = models.CharField(max_length=60, unique=True)
    valor = models.PositiveIntegerField()
    fecha_actualizacion = models.DateTimeField()
    actualizado_por = models.CharField(max_length=LONGITUD_CODIGO)  # código público de la cuenta que lo cambió

    objects = models.Manager()

    class Meta:
        db_table = "parametros"
        verbose_name = "parámetro"
        verbose_name_plural = "parámetros"

    def __str__(self):
        return f"{self.clave} = {self.valor}"
