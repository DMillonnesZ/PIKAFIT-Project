"""Entrada y salida JSON del módulo máquinas. Validan forma y tipo; las reglas de negocio van en services.py."""
from rest_framework import serializers

from core.campos import FechaHoraUTCField

from .constantes import MAXIMO_SECUNDARIOS, TAMANOS_PAGINA, Estado, Impacto, TipoOpcion


def _texto(nombre, largo, requerido=True):
    mensaje = f"Ingresa {nombre}."
    return serializers.CharField(
        max_length=largo, required=requerido, allow_blank=not requerido,
        error_messages={"required": mensaje, "blank": mensaje,
                        "max_length": f"Puede tener como máximo {largo} caracteres."},
    )


def _opcion(choices, mensaje):
    return serializers.ChoiceField(
        choices=choices, error_messages={"required": mensaje, "invalid_choice": mensaje, "null": mensaje},
    )


class _DatosMaquina(serializers.Serializer):
    nombre = _texto("el nombre de la máquina", 80)
    codigo_equipo = serializers.RegexField(
        r"^[A-Za-z0-9][A-Za-z0-9-]{0,19}$",
        error_messages={"required": "Ingresa el código de la máquina.", "blank": "Ingresa el código de la máquina.",
                        "invalid": "El código usa letras, números y guiones (máximo 20)."},
    )
    numero_serie = serializers.RegexField(
        r"^[A-Za-z0-9][A-Za-z0-9./-]{0,39}$",
        error_messages={"required": "Ingresa el número de serie.", "blank": "Ingresa el número de serie.",
                        "invalid": "El número de serie usa letras, números, puntos, barras o guiones (máximo 40)."},
    )
    marca = _texto("la marca", 60, requerido=False)
    # Identificadores del catálogo (services valida que existan y estén activos)
    categoria = _texto("la categoría", 120)
    grupo_principal = _texto("el grupo muscular principal", 120)
    grupos_secundarios = serializers.ListField(
        child=serializers.CharField(max_length=120), required=False, default=list, max_length=MAXIMO_SECUNDARIOS,
        error_messages={"max_length": f"Elige hasta {MAXIMO_SECUNDARIOS} grupos secundarios.",
                        "not_a_list": "Elige los grupos secundarios de la lista."},
    )
    impacto = _opcion(Impacto.choices, "Elige el nivel de impacto.")

    def validate(self, attrs):
        for campo in ("nombre", "marca"):
            if campo in attrs:
                attrs[campo] = " ".join(attrs[campo].split())
        if "nombre" in attrs and not attrs["nombre"]:
            raise serializers.ValidationError({"nombre": ["Ingresa el nombre de la máquina."]})
        for campo in ("codigo_equipo", "numero_serie"):
            if campo in attrs:
                attrs[campo] = attrs[campo].strip().upper()
        return attrs


class CrearMaquinaSerializer(_DatosMaquina):
    """Un administrador de sede no elige sede: va la suya."""

    sede = serializers.CharField(max_length=120, required=False, allow_blank=True, allow_null=True)
    estado = serializers.ChoiceField(choices=Estado.choices, required=False, default=Estado.OPERATIVA,
                                     error_messages={"invalid_choice": "Elige el estado inicial."})


class EditarMaquinaSerializer(_DatosMaquina):
    """Solo cambia lo enviado. La sede la cambia solo la administración general; el estado tiene su propia ruta."""

    sede = serializers.CharField(max_length=120, required=False, allow_blank=True)

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        for campo in self.fields.values():
            campo.required = False
        self.fields["grupos_secundarios"].default = serializers.empty  # sin enviar: no se tocan

    def validate(self, attrs):
        attrs = super().validate(attrs)
        if not attrs:
            raise serializers.ValidationError("Indica al menos un dato para cambiar.")
        return attrs


class CambiarEstadoSerializer(serializers.Serializer):
    estado = _opcion(Estado.choices, "Elige el estado.")


class FotoMaquinaSerializer(serializers.Serializer):
    foto = serializers.FileField(error_messages={"required": "Elige una foto.", "empty": "La foto está vacía.",
                                                 "invalid": "Elige una foto."})


class FiltrosMaquinasSerializer(serializers.Serializer):
    """?pagina, por_pagina, busqueda (nombre, código, serie o marca), sede, estado, categoria y grupo."""

    pagina = serializers.IntegerField(min_value=1, required=False, default=1)
    por_pagina = serializers.ChoiceField(choices=TAMANOS_PAGINA, required=False, default=TAMANOS_PAGINA[0],
                                         error_messages={"invalid_choice": "Muestra 6, 12 o 24 por página."})
    busqueda = serializers.CharField(max_length=100, required=False, allow_blank=True, default="")
    sede = serializers.CharField(max_length=120, required=False, allow_blank=True)
    estado = serializers.ChoiceField(choices=Estado.choices, required=False, allow_blank=True)
    categoria = serializers.CharField(max_length=120, required=False, allow_blank=True)
    grupo = serializers.CharField(max_length=120, required=False, allow_blank=True)  # principal o secundario


# Salida
class MaquinaSerializer(serializers.Serializer):
    """Contexto: "sedes" y "opciones" (pk → sede u opción del catálogo) y "request" (para la URL de la foto)."""

    identificador = serializers.CharField(read_only=True)
    nombre = serializers.CharField(read_only=True)
    codigo_equipo = serializers.CharField(read_only=True)
    numero_serie = serializers.CharField(read_only=True)
    marca = serializers.CharField(read_only=True)
    categoria = serializers.SerializerMethodField()
    grupo_principal = serializers.SerializerMethodField()
    grupos_secundarios = serializers.SerializerMethodField()
    impacto = serializers.CharField(read_only=True)
    impacto_texto = serializers.CharField(source="get_impacto_display", read_only=True)
    estado = serializers.CharField(read_only=True)
    estado_texto = serializers.CharField(source="get_estado_display", read_only=True)
    disponible = serializers.BooleanField(read_only=True)
    sede = serializers.SerializerMethodField()
    foto_url = serializers.SerializerMethodField()
    fecha_estado = FechaHoraUTCField(read_only=True)
    fecha_creacion = FechaHoraUTCField(read_only=True)

    def _opcion(self, pk):
        opcion = self.context.get("opciones", {}).get(pk)
        return {"identificador": opcion.identificador, "nombre": opcion.nombre} if opcion else None

    def get_categoria(self, obj):
        return self._opcion(obj.categoria_id)

    def get_grupo_principal(self, obj):
        return self._opcion(obj.grupo_principal_id)

    def get_grupos_secundarios(self, obj):
        return [grupo for grupo in (self._opcion(pk) for pk in obj.grupos_secundarios_ids) if grupo]

    def get_sede(self, obj):
        sede = self.context.get("sedes", {}).get(obj.sede_id)
        return {"identificador": sede.identificador, "nombre": sede.nombre} if sede else None

    def get_foto_url(self, obj):
        if not obj.foto:
            return None
        ruta = f"/api/v1/archivos/maquinas/{obj.foto}"
        request = self.context.get("request")
        return request.build_absolute_uri(ruta) if request else ruta


class EventoHistorialSerializer(serializers.Serializer):
    fecha = FechaHoraUTCField(read_only=True)
    responsable = serializers.CharField(read_only=True)
    accion = serializers.CharField(read_only=True)


# Catálogo
class CrearOpcionSerializer(serializers.Serializer):
    tipo = _opcion(TipoOpcion.choices, "Elige si es categoría o grupo muscular.")
    nombre = _texto("el nombre", 40)
    descripcion = _texto("la descripción", 80, requerido=False)

    def validate(self, attrs):
        for campo in ("nombre", "descripcion"):
            if campo in attrs:
                attrs[campo] = " ".join(attrs[campo].split())
        if "nombre" in attrs and not attrs["nombre"]:
            raise serializers.ValidationError({"nombre": ["Ingresa el nombre."]})
        return attrs


class EditarOpcionSerializer(CrearOpcionSerializer):
    """Solo cambia lo enviado; el tipo no cambia."""

    activa = serializers.BooleanField(required=False)

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        del self.fields["tipo"]
        for campo in self.fields.values():
            campo.required = False

    def validate(self, attrs):
        attrs = super().validate(attrs)
        if not attrs:
            raise serializers.ValidationError("Indica al menos un dato para cambiar.")
        return attrs


class OpcionSerializer(serializers.Serializer):
    identificador = serializers.CharField(read_only=True)
    nombre = serializers.CharField(read_only=True)
    descripcion = serializers.CharField(read_only=True)
    activa = serializers.BooleanField(read_only=True)
    en_uso = serializers.IntegerField(read_only=True)
