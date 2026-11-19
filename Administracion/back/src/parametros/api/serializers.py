"""Serializers del módulo parametros: validan la forma de lo que entra y dan formato a lo que sale."""
from rest_framework import serializers

from core.campos import FechaHoraUTCField

from parametros.aplicacion.services import mensaje_rango


class ActualizarParametroSerializer(serializers.Serializer):
    """
    Cuerpo de PATCH /parametros/<clave>. Recibe la definición del parámetro para que todo rechazo (vacío, texto,
    decimal) indique su rango (CA-060.2). El rango en sí lo valida el servicio.
    """

    valor = serializers.IntegerField()

    def __init__(self, *args, definicion, **kwargs):
        super().__init__(*args, **kwargs)
        rango = mensaje_rango(definicion)
        self.fields["valor"].error_messages.update(
            {"required": rango, "null": rango, "invalid": rango, "max_string_length": rango}
        )


class ActualizarParametrosSerializer(serializers.Serializer):
    """Cuerpo de PATCH /parametros: {"valores": {clave: valor, ...}}. Cada valor lo valida el servicio."""

    valores = serializers.DictField(
        allow_empty=False,
        error_messages={
            "required": "Envía los parámetros a guardar.",
            "empty": "Envía al menos un parámetro.",
            "not_a_dict": "Envía los parámetros como pares clave y valor.",
        },
    )


class ParametroSerializer(serializers.Serializer):
    """Parámetro con su valor vigente, su rango y quién lo cambió por última vez (si alguien lo cambió)."""

    clave = serializers.CharField(read_only=True)
    nombre = serializers.CharField(read_only=True)
    descripcion = serializers.CharField(read_only=True)
    unidad = serializers.CharField(read_only=True)
    minimo = serializers.IntegerField(read_only=True)
    maximo = serializers.IntegerField(read_only=True)
    por_defecto = serializers.IntegerField(read_only=True)
    grupo = serializers.CharField(read_only=True)
    grupo_nombre = serializers.CharField(read_only=True)
    valor = serializers.IntegerField(read_only=True)
    fecha_actualizacion = FechaHoraUTCField(read_only=True)
    actualizado_por = serializers.CharField(read_only=True)
