"""Entrada y salida JSON del catálogo de planes. Validan forma y tipo; las reglas de negocio van en services.py."""
from decimal import Decimal

from rest_framework import serializers

from core.campos import FechaHoraUTCField

from planes.dominio import textos
from planes.persistencia.models import Tema, UnidadDuracion

MAXIMOS_DURACION = {textos.DIAS: 90, textos.MESES: 36}
PRECIO_MAXIMO = Decimal("99999.99")
MAXIMO_BENEFICIOS = 12
LARGO_BENEFICIO = 80
ESTADOS = (("activo", "Activo"), ("inactivo", "Inactivo"))


class BeneficiosField(serializers.ListField):
    """Lo que incluye el plan ("Acceso ilimitado", "Clases grupales"…), sin espacios de más ni repetidos."""

    def __init__(self, **kwargs):
        super().__init__(
            child=serializers.CharField(max_length=LARGO_BENEFICIO, error_messages={
                "blank": "Un beneficio no puede estar vacío.",
                "max_length": f"Cada beneficio puede tener como máximo {LARGO_BENEFICIO} caracteres."}),
            max_length=MAXIMO_BENEFICIOS,
            error_messages={"max_length": f"Un plan puede tener como máximo {MAXIMO_BENEFICIOS} beneficios."},
            **kwargs,
        )

    def to_internal_value(self, data):
        beneficios = [" ".join(texto.split()) for texto in super().to_internal_value(data)]
        claves = [texto.lower() for texto in beneficios]
        if len(set(claves)) != len(claves):
            raise serializers.ValidationError("Hay beneficios repetidos.")
        return beneficios


class _DatosPlan(serializers.Serializer):
    nombre = serializers.CharField(
        max_length=60,
        error_messages={"required": "Ingresa el nombre del plan.", "blank": "Ingresa el nombre del plan.",
                        "max_length": "El nombre puede tener como máximo 60 caracteres."},
    )
    descripcion = serializers.CharField(
        max_length=200, required=False, allow_blank=True,
        error_messages={"max_length": "La descripción puede tener como máximo 200 caracteres."},
    )
    duracion = serializers.IntegerField(
        min_value=1,
        error_messages={
            "required": "Indica la duración.", "null": "Indica la duración.",
            "invalid": "La duración es un número entero.", "min_value": "La duración debe ser de al menos 1.",
        },
    )
    unidad_duracion = serializers.ChoiceField(
        choices=UnidadDuracion.choices, required=False,
        error_messages={"invalid_choice": "La duración va en días o en meses."},
    )
    precio = serializers.DecimalField(
        max_digits=8, decimal_places=2, min_value=Decimal("0.01"), max_value=PRECIO_MAXIMO,
        error_messages={
            "required": "Indica el precio.", "null": "Indica el precio.",
            "invalid": "El precio es un número, por ejemplo 120 o 99.90.",
            "min_value": "El precio debe ser mayor que cero.",
            "max_value": "El precio no puede pasar de S/ 99,999.99.",
            "max_decimal_places": "El precio tiene como máximo 2 decimales.",
            "max_digits": "El precio no puede pasar de S/ 99,999.99.",
            "max_whole_digits": "El precio no puede pasar de S/ 99,999.99.",
        },
    )
    beneficios = BeneficiosField(required=False)
    # Tarjeta que ve el socio
    tema = serializers.ChoiceField(choices=Tema.choices, required=False,
                                   error_messages={"invalid_choice": "Elige un color de la lista."})
    insignia = serializers.CharField(max_length=20, required=False, allow_blank=True, error_messages={
        "max_length": "La insignia puede tener como máximo 20 caracteres."})
    nota = serializers.CharField(max_length=80, required=False, allow_blank=True, error_messages={
        "max_length": "La nota puede tener como máximo 80 caracteres."})

    def validate(self, attrs):
        for campo in ("nombre", "descripcion", "insignia", "nota"):
            if campo in attrs:
                attrs[campo] = " ".join(attrs[campo].split())
        if "nombre" in attrs and not attrs["nombre"]:
            raise serializers.ValidationError({"nombre": ["Ingresa el nombre del plan."]})
        return attrs


def validar_duracion(duracion: int, unidad: str) -> None:
    """La duración máxima depende de la unidad: hasta 90 días o hasta 36 meses."""
    maximo = MAXIMOS_DURACION[unidad]
    if duracion > maximo:
        nombre = "días" if unidad == textos.DIAS else "meses"
        raise serializers.ValidationError({"duracion": [f"La duración va de 1 a {maximo} {nombre}."]})


class CrearPlanSerializer(_DatosPlan):
    def validate(self, attrs):
        attrs = super().validate(attrs)
        attrs.setdefault("unidad_duracion", textos.MESES)
        validar_duracion(attrs["duracion"], attrs["unidad_duracion"])
        return attrs


class EditarPlanSerializer(_DatosPlan):
    """Solo cambia lo enviado. El precio y la duración nuevos rigen para las membresías que se registren después."""

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        for campo in self.fields.values():
            campo.required = False

    def validate(self, attrs):
        attrs = super().validate(attrs)
        if not attrs:
            raise serializers.ValidationError("Indica al menos un dato para cambiar.")
        return attrs


class CambiarEstadoPlanSerializer(serializers.Serializer):
    activo = serializers.BooleanField(
        error_messages={"required": "Indica si el plan queda activo.", "invalid": "Indica true o false."},
    )


class FotoPlanSerializer(serializers.Serializer):
    """La imagen de fondo de la tarjeta del plan."""

    foto = serializers.FileField(error_messages={"required": "Elige una imagen.", "empty": "La imagen está vacía.",
                                                 "invalid": "Elige una imagen."})


class IconoPlanSerializer(serializers.Serializer):
    icono = serializers.FileField(error_messages={"required": "Elige un icono.", "empty": "El icono está vacío.",
                                                  "invalid": "Elige un icono."})


class FiltrosPlanesSerializer(serializers.Serializer):
    """?busqueda (nombre o descripción), ?estado (activo o inactivo) y ?tipo (mensual, anual, diario…)."""

    busqueda = serializers.CharField(max_length=100, required=False, allow_blank=True, default="")
    estado = serializers.ChoiceField(choices=ESTADOS, required=False, allow_blank=True)
    tipo = serializers.ChoiceField(choices=textos.TIPOS, required=False, allow_blank=True)


class PaginaSerializer(serializers.Serializer):
    pagina = serializers.IntegerField(min_value=1, required=False, default=1)


# Salida
class PlanSerializer(serializers.Serializer):
    """Contexto: "socios" (pk → socios con membresía vigente en el plan) y "request" (para la URL de la foto)."""

    identificador = serializers.CharField(read_only=True)
    nombre = serializers.CharField(read_only=True)
    descripcion = serializers.CharField(read_only=True)
    duracion = serializers.IntegerField(read_only=True)
    unidad_duracion = serializers.CharField(read_only=True)
    duracion_texto = serializers.CharField(read_only=True)
    periodo_texto = serializers.CharField(read_only=True)
    tipo = serializers.SerializerMethodField()
    tipo_texto = serializers.SerializerMethodField()
    precio = serializers.DecimalField(max_digits=8, decimal_places=2, read_only=True)
    precio_texto = serializers.SerializerMethodField()
    beneficios = serializers.ListField(child=serializers.CharField(), read_only=True)
    foto_url = serializers.SerializerMethodField()  # imagen de fondo de la tarjeta
    icono_url = serializers.SerializerMethodField()
    tema = serializers.CharField(read_only=True)
    insignia = serializers.CharField(read_only=True)
    nota = serializers.CharField(read_only=True)
    activo = serializers.BooleanField(read_only=True)
    socios = serializers.SerializerMethodField()
    fecha_creacion = FechaHoraUTCField(read_only=True)

    def get_tipo(self, obj) -> str:
        return obj.tipo[0]

    def get_tipo_texto(self, obj) -> str:
        return obj.tipo[1]

    def get_precio_texto(self, obj) -> str:
        return textos.soles(obj.precio)

    def _url(self, nombre):
        if not nombre:
            return None
        ruta = f"/api/v1/archivos/planes/{nombre}"
        request = self.context.get("request")
        return request.build_absolute_uri(ruta) if request else ruta

    def get_foto_url(self, obj) -> str | None:
        return self._url(obj.foto)

    def get_icono_url(self, obj) -> str | None:
        return self._url(obj.icono)

    def get_socios(self, obj) -> int:
        return self.context.get("socios", {}).get(obj.pk, 0)


class SuscripcionSerializer(serializers.Serializer):
    """Una membresía del plan: quién, en qué sede, desde cuándo y en qué estado está."""

    fecha_registro = FechaHoraUTCField(read_only=True)
    socio = serializers.DictField(read_only=True)
    sede = serializers.CharField(read_only=True)
    fecha_inicio = serializers.DateField(read_only=True)
    fecha_fin = serializers.DateField(read_only=True)
    tipo = serializers.CharField(read_only=True)
    tipo_texto = serializers.CharField(read_only=True)
    precio_texto = serializers.CharField(read_only=True)
    estado = serializers.CharField(read_only=True)
    estado_texto = serializers.CharField(read_only=True)


class SocioDelPlanSerializer(serializers.Serializer):
    identificador = serializers.CharField(read_only=True)
    nombre = serializers.CharField(read_only=True)


class DetallePlanSerializer(PlanSerializer):
    """
    Detalle: además, los números del plan, sus últimas suscripciones y una muestra de sus socios (los avatares; el
    total es socios). Todo llega en el contexto.
    """

    estadisticas = serializers.SerializerMethodField()
    ultimas_suscripciones = serializers.SerializerMethodField()
    socios_muestra = serializers.SerializerMethodField()

    def get_estadisticas(self, obj):
        return self.context["estadisticas"]

    def get_ultimas_suscripciones(self, obj):
        return SuscripcionSerializer(self.context["ultimas"], many=True).data

    def get_socios_muestra(self, obj):
        return SocioDelPlanSerializer(self.context["muestra"], many=True).data


class EventoHistorialSerializer(serializers.Serializer):
    fecha = FechaHoraUTCField(read_only=True)
    responsable = serializers.CharField(read_only=True)
    accion = serializers.CharField(read_only=True)
