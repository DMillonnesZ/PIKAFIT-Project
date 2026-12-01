"""Entrada y salida JSON del módulo comunicados. Validan forma y tipo; las reglas de negocio van en services.py."""
from rest_framework import serializers

from core.campos import FechaHoraUTCField, ListaField

from comunicados.aplicacion import services
from comunicados.dominio.constantes import LARGO_MENSAJE, LARGO_TITULO, PERIODOS, TAMANOS_PAGINA, Accion, Estado, Tipo


def _texto(nombre, largo):
    mensaje = f"Ingresa {nombre}."
    return serializers.CharField(
        max_length=largo, error_messages={"required": mensaje, "blank": mensaje,
                                          "max_length": f"Puede tener como máximo {largo} caracteres."},
    )


def _opcion(choices, mensaje, **kwargs):
    return serializers.ChoiceField(
        choices=choices, error_messages={"required": mensaje, "invalid_choice": mensaje, "null": mensaje}, **kwargs,
    )


def _fecha(mensaje):
    return FechaHoraUTCField(required=False, allow_null=True,
                             error_messages={"invalid": mensaje, "date": mensaje, "make_aware": mensaje})


class CrearComunicadoSerializer(serializers.Serializer):
    titulo = _texto("el título", LARGO_TITULO)
    mensaje = _texto("el mensaje", LARGO_MENSAJE)
    tipo = _opcion(Tipo.choices, "Elige el tipo de comunicado.")
    # Vacío: todas las sedes (solo la gerencia general); el de sede siempre publica en la suya
    sede = serializers.CharField(max_length=120, required=False, allow_blank=True)
    accion = _opcion(Accion.choices, "Elige cuándo publicarlo.")
    fecha_programada = _fecha("Ingresa una fecha y hora válidas.")
    visible_hasta = _fecha("Ingresa una fecha y hora válidas.")
    notificar = serializers.BooleanField(required=False, default=False)

    def validate(self, attrs):
        for campo in ("titulo", "mensaje"):
            if campo in attrs:
                # El título en una línea; el mensaje conserva sus saltos de línea pero sin espacios sobrantes
                attrs[campo] = (" ".join(attrs[campo].split()) if campo == "titulo"
                                else "\n".join(linea.rstrip() for linea in attrs[campo].strip().splitlines()))
                if not attrs[campo]:
                    nombre = "título" if campo == "titulo" else "mensaje"
                    raise serializers.ValidationError({campo: [f"Ingresa el {nombre}."]})
        return attrs


class EditarComunicadoSerializer(CrearComunicadoSerializer):
    """Solo cambia lo enviado."""

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        for campo in self.fields.values():
            campo.required = False
        self.fields["notificar"].default = serializers.empty

    def validate(self, attrs):
        attrs = super().validate(attrs)
        if not attrs:
            raise serializers.ValidationError("Indica al menos un dato para cambiar.")
        return attrs


class FotoComunicadoSerializer(serializers.Serializer):
    foto = serializers.FileField(error_messages={"required": "Elige una imagen.", "empty": "La imagen está vacía.",
                                                 "invalid": "Elige una imagen."})


class FiltrosComunicadosSerializer(serializers.Serializer):
    """
    ?pagina, por_pagina, busqueda (título o mensaje), estado, periodo (7, 30 o 90 días) y sede. Estado y sede aceptan
    varios separados por comas (cualquiera de ellos).
    """

    pagina = serializers.IntegerField(min_value=1, required=False, default=1)
    por_pagina = serializers.ChoiceField(choices=TAMANOS_PAGINA, required=False, default=TAMANOS_PAGINA[0],
                                         error_messages={"invalid_choice": "Muestra 10, 20 o 50 por página."})
    busqueda = serializers.CharField(max_length=80, required=False, allow_blank=True, trim_whitespace=True)
    estado = ListaField(opciones=Estado.values, mensaje="Elige estados de la lista.")
    periodo = serializers.ChoiceField(choices=PERIODOS, required=False, allow_blank=True)
    sede = ListaField(mensaje="Elige sedes de la lista.")


class ComunicadoSerializer(serializers.Serializer):
    """Contexto: "sedes", "autores", "cuenta" y "ahora" (services.contexto) y "request" (para la URL de la imagen)."""

    identificador = serializers.CharField(read_only=True)
    titulo = serializers.CharField(read_only=True)
    mensaje = serializers.CharField(read_only=True)
    tipo = serializers.CharField(read_only=True)
    tipo_texto = serializers.CharField(source="get_tipo_display", read_only=True)
    estado = serializers.SerializerMethodField()
    estado_texto = serializers.SerializerMethodField()
    sede = serializers.SerializerMethodField()
    destino = serializers.SerializerMethodField()
    foto_url = serializers.SerializerMethodField()
    notificar = serializers.BooleanField(read_only=True)
    notificacion_enviada = serializers.BooleanField(read_only=True)
    fecha_publicacion = FechaHoraUTCField(read_only=True)
    visible_hasta = FechaHoraUTCField(read_only=True)
    fecha_creacion = FechaHoraUTCField(read_only=True)
    autor = serializers.SerializerMethodField()
    editable = serializers.SerializerMethodField()

    def _estado(self, obj):
        return services.estado_de(obj, self.context.get("ahora"))

    def get_estado(self, obj):
        return self._estado(obj)

    def get_estado_texto(self, obj):
        return Estado(self._estado(obj)).label

    def get_sede(self, obj):
        sede = self.context.get("sedes", {}).get(obj.sede_id) if obj.sede_id else None
        return {"identificador": sede.identificador, "nombre": sede.nombre} if sede else None

    def get_destino(self, obj):
        """"Todas las sedes" o el nombre de la sede."""
        sede = self.get_sede(obj)
        return sede["nombre"] if sede else "Todas las sedes"

    def get_foto_url(self, obj):
        if not obj.foto:
            return None
        ruta = f"/api/v1/archivos/comunicados/{obj.foto}"
        request = self.context.get("request")
        return request.build_absolute_uri(ruta) if request else ruta

    def get_autor(self, obj):
        autor = self.context.get("autores", {}).get(obj.autor_id)
        return autor.nombre_completo if autor else "Cuenta eliminada"

    def get_editable(self, obj):
        cuenta = self.context.get("cuenta")
        return bool(cuenta) and services.editable(obj, cuenta)


class EventoSerializer(serializers.Serializer):
    fecha = FechaHoraUTCField(read_only=True)
    responsable = serializers.CharField(read_only=True)
    accion = serializers.CharField(read_only=True)
