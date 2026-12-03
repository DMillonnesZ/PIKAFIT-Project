"""Entrada y salida JSON del módulo sedes. Validan forma y tipo; las reglas de negocio van en services.py."""
import re

from rest_framework import serializers

from core.campos import FechaHoraUTCField

from sedes.dominio.constantes import DEPARTAMENTOS

PATRON_TELEFONO = re.compile(r"^\d{9}$")
# Rectángulo que contiene al Perú: un punto fuera es un error al marcar el mapa
LATITUD_PERU = (-18.5, 0.1)
LONGITUD_PERU = (-81.5, -68.5)
FORMATO_HORA = "%H:%M"


def _texto(nombre, maximo, requerido=True):
    mensaje = f"Ingresa {nombre}."
    return serializers.CharField(
        max_length=maximo,
        required=requerido,
        allow_blank=not requerido,
        error_messages={"required": mensaje, "blank": mensaje,
                        "max_length": f"Puede tener como máximo {maximo} caracteres."},
    )


class TelefonoField(serializers.CharField):
    """Teléfono peruano de 9 dígitos; el +51 es opcional y se guarda solo el número, sin espacios ni guiones."""

    def to_internal_value(self, data):
        texto = re.sub(r"^\+51", "", re.sub(r"[\s\-()]", "", super().to_internal_value(data)))
        if texto and not PATRON_TELEFONO.fullmatch(texto):
            raise serializers.ValidationError("El teléfono debe tener 9 dígitos.")
        return texto


def _hora(nombre):
    return serializers.TimeField(
        format=FORMATO_HORA,
        input_formats=[FORMATO_HORA, "%H:%M:%S"],
        error_messages={"required": f"Indica la hora de {nombre}.", "null": f"Indica la hora de {nombre}.",
                        "invalid": "Usa el formato de 24 horas, por ejemplo 06:00."},
    )


def validar_ubicacion(attrs) -> None:
    """Textos sin espacios de más, correo en minúsculas y el punto del mapa completo y dentro del Perú."""
    for campo in ("nombre", "direccion", "provincia", "distrito", "descripcion"):
        if campo in attrs:
            attrs[campo] = " ".join(attrs[campo].split())
    if "correo" in attrs:
        attrs["correo"] = attrs["correo"].strip().lower()
    # El punto del mapa va completo o no va
    if ("latitud" in attrs) != ("longitud" in attrs) or (
        "latitud" in attrs and (attrs["latitud"] is None) != (attrs["longitud"] is None)
    ):
        raise serializers.ValidationError({"ubicacion": ["Marca la ubicación en el mapa."]})
    latitud, longitud = attrs.get("latitud"), attrs.get("longitud")
    if latitud is not None and longitud is not None and not (
        LATITUD_PERU[0] <= latitud <= LATITUD_PERU[1] and LONGITUD_PERU[0] <= longitud <= LONGITUD_PERU[1]
    ):
        raise serializers.ValidationError({"ubicacion": ["El punto del mapa debe estar en el Perú."]})


def campo_departamento():
    return serializers.ChoiceField(
        choices=DEPARTAMENTOS,
        error_messages={"required": "Elige el departamento.", "invalid_choice": "Elige un departamento de la lista."},
    )


class _DatosSede(serializers.Serializer):
    nombre = _texto("el nombre de la sede", 80)
    descripcion = _texto("una descripción", 300, requerido=False)
    direccion = _texto("la dirección", 150)
    departamento = campo_departamento()
    provincia = _texto("la provincia", 60)
    distrito = _texto("el distrito", 60)
    latitud = serializers.FloatField(required=False, allow_null=True, min_value=-90, max_value=90)
    longitud = serializers.FloatField(required=False, allow_null=True, min_value=-180, max_value=180)
    telefono = TelefonoField(max_length=20, error_messages={"required": "Ingresa el teléfono principal.",
                                                            "blank": "Ingresa el teléfono principal."})
    telefono_secundario = TelefonoField(max_length=20, required=False, allow_blank=True)
    correo = serializers.EmailField(required=False, allow_blank=True, max_length=254,
                                    error_messages={"invalid": "Ingresa un correo electrónico válido."})
    hora_apertura = _hora("apertura")
    hora_cierre = _hora("cierre")

    def validate(self, attrs):
        validar_ubicacion(attrs)
        # Si solo llega una de las dos horas (edición), services la compara con la guardada
        apertura, cierre = attrs.get("hora_apertura"), attrs.get("hora_cierre")
        if apertura and cierre and apertura >= cierre:
            raise serializers.ValidationError({"hora_cierre": ["La hora de cierre debe ser después de la apertura."]})
        return attrs


class CrearSedeSerializer(_DatosSede):
    pass


class EditarSedeSerializer(_DatosSede):
    """Solo cambia lo que se envía."""

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        for campo in self.fields.values():
            campo.required = False

    def validate(self, attrs):
        if not attrs:
            raise serializers.ValidationError("Indica al menos un dato para cambiar.")
        return super().validate(attrs)


class CambiarEstadoSedeSerializer(serializers.Serializer):
    activa = serializers.BooleanField(error_messages={"required": "Indica si la sede queda activa."})


class FotoSedeSerializer(serializers.Serializer):
    foto = serializers.FileField(error_messages={"required": "Elige una foto.", "empty": "La foto está vacía.",
                                                 "invalid": "Elige una foto."})


# Salida
class SedeSerializer(serializers.Serializer):
    identificador = serializers.CharField(read_only=True)
    nombre = serializers.CharField(read_only=True)
    descripcion = serializers.CharField(read_only=True)
    direccion = serializers.CharField(read_only=True)
    departamento = serializers.CharField(read_only=True)
    provincia = serializers.CharField(read_only=True)
    distrito = serializers.CharField(read_only=True)
    latitud = serializers.FloatField(read_only=True)
    longitud = serializers.FloatField(read_only=True)
    telefono = serializers.CharField(read_only=True)
    telefono_secundario = serializers.CharField(read_only=True)
    correo = serializers.CharField(read_only=True)
    hora_apertura = serializers.TimeField(format=FORMATO_HORA, read_only=True)
    hora_cierre = serializers.TimeField(format=FORMATO_HORA, read_only=True)
    activa = serializers.BooleanField(read_only=True)
    principal = serializers.BooleanField(read_only=True)
    foto_url = serializers.SerializerMethodField()
    administradores = serializers.SerializerMethodField()
    fecha_creacion = FechaHoraUTCField(read_only=True)

    def get_foto_url(self, obj):
        if not obj.foto:
            return None
        ruta = f"/api/v1/archivos/sedes/{obj.foto}"
        request = self.context.get("request")
        return request.build_absolute_uri(ruta) if request else ruta

    def get_administradores(self, obj):
        return self.context.get("administradores", {}).get(obj.pk, [])
