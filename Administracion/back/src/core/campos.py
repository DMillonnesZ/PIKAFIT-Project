"""Campos de serializer compartidos por todos los módulos."""
from datetime import timezone as dt_timezone

from rest_framework import serializers

FORMATO_FECHA_HORA_UTC = "%Y-%m-%dT%H:%M:%SZ"


class ListaField(serializers.Field):
    """
    Varios valores en un mismo parámetro, separados por comas (?estado=vigente,por_vencer) → lista sin repetidos.
    Sin el parámetro o vacío: lista vacía (no filtra). Con opciones, cada valor debe ser una de ellas.
    """

    MAXIMO = 50

    def __init__(self, *, opciones=None, largo_maximo=120, mensaje="Elige opciones de la lista.", **kwargs):
        kwargs.setdefault("required", False)
        kwargs.setdefault("default", list)
        super().__init__(**kwargs)
        self.opciones = {str(opcion) for opcion in opciones} if opciones is not None else None
        self.largo_maximo = largo_maximo
        self.mensaje = mensaje

    def to_internal_value(self, data):
        if not isinstance(data, str):
            raise serializers.ValidationError(self.mensaje)
        valores = list(dict.fromkeys(parte.strip() for parte in data.split(",") if parte.strip()))
        if len(valores) > self.MAXIMO or any(len(valor) > self.largo_maximo for valor in valores):
            raise serializers.ValidationError(self.mensaje)
        if self.opciones is not None and not set(valores) <= self.opciones:
            raise serializers.ValidationError(self.mensaje)
        return valores

    def to_representation(self, value):
        return ",".join(value)


class FechaHoraUTCField(serializers.DateTimeField):
    """Fecha y hora en UTC con formato ISO-8601 sin fracciones de segundo. Ejemplo: 2026-10-22T05:57:37Z."""

    def __init__(self, **kwargs):
        kwargs.setdefault("format", FORMATO_FECHA_HORA_UTC)
        kwargs.setdefault("default_timezone", dt_timezone.utc)
        super().__init__(**kwargs)
