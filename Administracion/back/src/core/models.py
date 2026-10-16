"""Modelos base reutilizables por cualquier app del panel."""
from django.db import models

from .identificadores import LONGITUD_CODIGO, armar_identificador, generar_codigo


class ConIdentificadorPublico(models.Model):
    """Agrega un código público fijo y único. El _id interno nunca sale de la API."""

    codigo = models.CharField(max_length=LONGITUD_CODIGO, unique=True, editable=False, default=generar_codigo)

    class Meta:
        abstract = True

    def armar_slug(self):
        """Cada modelo define qué campos forman la parte legible del identificador."""
        raise NotImplementedError("El modelo debe implementar armar_slug().")

    @property
    def identificador(self):
        """Slug actual más código fijo: si cambia el nombre cambia el slug, el código no."""
        return armar_identificador(self.armar_slug(), self.codigo)