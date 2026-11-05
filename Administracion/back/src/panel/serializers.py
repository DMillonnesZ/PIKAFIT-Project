"""Formato de salida del resumen de Inicio."""
from rest_framework import serializers


class ActividadSerializer(serializers.Serializer):
    fecha = serializers.DateTimeField()
    responsable = serializers.CharField()
    accion = serializers.CharField()
