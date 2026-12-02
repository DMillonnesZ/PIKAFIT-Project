"""Entrada y salida JSON del catálogo de rutinas. Validan forma y tipo; las reglas de negocio van en services.py."""
from rest_framework import serializers

from core.campos import FechaHoraUTCField, ListaField
from rutinas.dominio.constantes import (
    DESCANSO_MAXIMO,
    DURACION_MAXIMA,
    DURACION_MINIMA,
    MAXIMO_EJERCICIOS,
    SERIES_MAXIMAS,
    TAMANOS_PAGINA,
    Nivel,
    Objetivo,
)


def _texto(nombre, largo, requerido=True):
    mensaje = f"Ingresa {nombre}."
    errores = {"required": mensaje, "blank": mensaje, "null": mensaje,
               "max_length": f"Puede tener como máximo {largo} caracteres."}
    if requerido:
        return serializers.CharField(max_length=largo, error_messages=errores)
    return serializers.CharField(max_length=largo, required=False, allow_blank=True, default="", error_messages=errores)


def _entero(minimo, maximo, mensaje):
    return serializers.IntegerField(min_value=minimo, max_value=maximo, error_messages={
        "required": mensaje, "invalid": mensaje, "null": mensaje, "min_value": mensaje, "max_value": mensaje,
    })


def _opcion(choices, mensaje):
    return serializers.ChoiceField(
        choices=choices, error_messages={"required": mensaje, "invalid_choice": mensaje, "null": mensaje},
    )


def _limpiar(texto: str) -> str:
    return " ".join(texto.split())


class EjercicioEntradaSerializer(serializers.Serializer):
    clave = serializers.CharField(max_length=16, required=False, allow_blank=True)  # vacía: ejercicio nuevo
    nombre = _texto("el nombre del ejercicio", 60)
    maquina = _texto("la máquina", 120)
    series = _entero(1, SERIES_MAXIMAS, f"Indica de 1 a {SERIES_MAXIMAS} series.")
    repeticiones = serializers.RegexField(
        r"^\s*\d{1,3}(\s*-\s*\d{1,3})?(\s*(s|seg|min))?\s*$",
        error_messages={"required": "Indica las repeticiones.", "blank": "Indica las repeticiones.",
                        "invalid": "Usa un número, un rango (8-10) o un tiempo (30 s)."},
    )
    descanso_segundos = _entero(0, DESCANSO_MAXIMO, f"Indica el descanso entre 0 y {DESCANSO_MAXIMO} segundos.")

    def validate(self, attrs):
        attrs["nombre"] = _limpiar(attrs["nombre"])
        if not attrs["nombre"]:
            raise serializers.ValidationError({"nombre": ["Ingresa el nombre del ejercicio."]})
        attrs["repeticiones"] = _limpiar(attrs["repeticiones"]).replace(" - ", "-")
        return attrs


class RutinaEntradaSerializer(serializers.Serializer):
    """Alta y edición (se envía la rutina completa). La sede solo la manda la gerencia general."""

    nombre = _texto("el nombre de la rutina", 80)
    descripcion = _texto("la descripción", 240, requerido=False)
    objetivo = _opcion(Objetivo.choices, "Elige el objetivo.")
    nivel = _opcion(Nivel.choices, "Elige el nivel.")
    duracion_minutos = _entero(DURACION_MINIMA, DURACION_MAXIMA,
                               f"Indica la duración entre {DURACION_MINIMA} y {DURACION_MAXIMA} minutos.")
    sede = serializers.CharField(max_length=120, required=False, allow_blank=True, allow_null=True)
    ejercicios = EjercicioEntradaSerializer(many=True, allow_empty=False, max_length=MAXIMO_EJERCICIOS, error_messages={
        "required": "Agrega al menos un ejercicio.", "empty": "Agrega al menos un ejercicio.",
        "max_length": f"Agrega hasta {MAXIMO_EJERCICIOS} ejercicios.", "not_a_list": "Agrega los ejercicios.",
    })

    def validate(self, attrs):
        attrs["nombre"] = _limpiar(attrs["nombre"])
        attrs["descripcion"] = _limpiar(attrs.get("descripcion", ""))
        if not attrs["nombre"]:
            raise serializers.ValidationError({"nombre": ["Ingresa el nombre de la rutina."]})
        return attrs


def validar_rutina(datos) -> dict:
    """
    Valida la rutina completa. Los errores de cada ejercicio salen como "ejercicios.<posición>.<campo>" para que el
    formulario los muestre junto al ejercicio que corresponde.
    """
    serializer = RutinaEntradaSerializer(data=datos)
    if serializer.is_valid():
        return dict(serializer.validated_data)
    errores = dict(serializer.errors)
    por_ejercicio = errores.pop("ejercicios", None)
    if isinstance(por_ejercicio, list) and any(isinstance(item, dict) for item in por_ejercicio):
        for posicion, item in enumerate(por_ejercicio):
            for campo, mensajes in (item or {}).items():
                errores[f"ejercicios.{posicion}.{campo}"] = mensajes
    elif por_ejercicio is not None:
        errores["ejercicios"] = por_ejercicio
    raise serializers.ValidationError(errores)


class DestacadaSerializer(serializers.Serializer):
    destacada = serializers.BooleanField(error_messages={"required": "Indica si es destacada."})


class MedioSerializer(serializers.Serializer):
    medio = serializers.FileField(error_messages={
        "required": "Elige una foto, un GIF o un video.", "empty": "El archivo está vacío.",
        "invalid": "Elige una foto, un GIF o un video.",
    })


class GenerarSerializer(serializers.Serializer):
    """persona: quién hace el ejercicio en el video; sin elegir, se alterna por ejercicio."""

    persona = serializers.ChoiceField(choices=("mujer", "hombre"), required=False, allow_null=True, default=None,
                                      error_messages={"invalid_choice": "Elige mujer u hombre."})
    usar_foto = serializers.BooleanField(required=False, default=True)  # parte de la foto de la máquina si tiene
    indicaciones = serializers.CharField(max_length=200, required=False, allow_blank=True, default="",
                                         error_messages={"max_length": "Puede tener como máximo 200 caracteres."})


class FiltrosRutinasSerializer(serializers.Serializer):
    """?pagina, por_pagina, busqueda, objetivo, nivel y sede (varios separados por comas) y mias."""

    pagina = serializers.IntegerField(min_value=1, required=False, default=1)
    por_pagina = serializers.ChoiceField(choices=TAMANOS_PAGINA, required=False, default=TAMANOS_PAGINA[0],
                                         error_messages={"invalid_choice": "Muestra 6, 12 o 24 por página."})
    busqueda = serializers.CharField(max_length=100, required=False, allow_blank=True, default="")
    objetivo = ListaField(opciones=Objetivo.values, mensaje="Elige objetivos de la lista.")
    nivel = ListaField(opciones=Nivel.values, mensaje="Elige niveles de la lista.")
    sede = ListaField(mensaje="Elige sedes de la lista.")
    mias = serializers.BooleanField(required=False, default=False)


class MaquinasSedeSerializer(serializers.Serializer):
    sede = serializers.CharField(max_length=120, required=False, allow_blank=True, default="")


class PerfilSerializer(serializers.Serializer):
    """Perfil de ejemplo para probar la clasificación (no son datos de un socio)."""

    objetivo = _opcion(Objetivo.choices, "Elige el objetivo.")
    imc = serializers.FloatField(min_value=12, max_value=60, error_messages={
        "required": "Indica el IMC.", "invalid": "Indica el IMC.", "min_value": "El IMC va de 12 a 60.",
        "max_value": "El IMC va de 12 a 60."})
    masa_muscular = serializers.FloatField(min_value=10, max_value=70, error_messages={
        "required": "Indica la masa muscular.", "invalid": "Indica la masa muscular.",
        "min_value": "La masa muscular va de 10 % a 70 %.", "max_value": "La masa muscular va de 10 % a 70 %."})
    movilidad_limitada = serializers.BooleanField(required=False, default=False)
    molestias = serializers.BooleanField(required=False, default=False)
    cantidad = serializers.IntegerField(min_value=1, max_value=10, required=False, default=3)


# Salida
def _medio(nombre, tipo, request):
    if not nombre:
        return None
    ruta = f"/api/v1/archivos/rutinas/{nombre}"
    return {"url": request.build_absolute_uri(ruta) if request else ruta, "tipo": tipo}


class RutinaSerializer(serializers.Serializer):
    """Contexto: "sedes" y "maquinas" (pk → registro), "cuenta" (para saber si la puede cambiar) y "request"."""

    identificador = serializers.CharField(read_only=True)
    nombre = serializers.CharField(read_only=True)
    descripcion = serializers.CharField(read_only=True)
    objetivo = serializers.CharField(read_only=True)
    objetivo_texto = serializers.CharField(source="get_objetivo_display", read_only=True)
    nivel = serializers.CharField(read_only=True)
    nivel_texto = serializers.CharField(source="get_nivel_display", read_only=True)
    duracion_minutos = serializers.IntegerField(read_only=True)
    sede = serializers.SerializerMethodField()
    destacada = serializers.BooleanField(read_only=True)
    editable = serializers.SerializerMethodField()
    mia = serializers.SerializerMethodField()
    portada = serializers.SerializerMethodField()
    portada_rutina = serializers.SerializerMethodField()
    generando = serializers.SerializerMethodField()
    ejercicios = serializers.SerializerMethodField()
    fecha_creacion = FechaHoraUTCField(read_only=True)

    def get_sede(self, obj):
        sede = self.context.get("sedes", {}).get(obj.sede_id)
        return {"identificador": sede.identificador, "nombre": sede.nombre} if sede else None

    def get_editable(self, obj):
        from rutinas.aplicacion.services import editable

        cuenta = self.context.get("cuenta")
        return bool(cuenta) and editable(obj, cuenta)

    def get_mia(self, obj):
        cuenta = self.context.get("cuenta")
        return bool(cuenta) and obj.creada_por == cuenta.pk

    def get_portada(self, obj):
        """La imagen de la tarjeta: la foto, GIF o video propio de la rutina o, si no tiene, el primero de sus ejercicios."""
        request = self.context.get("request")
        if obj.portada:
            return _medio(obj.portada, obj.portada_tipo, request)
        for ejercicio in obj.ejercicios:
            if ejercicio.medio:
                return _medio(ejercicio.medio, ejercicio.medio_tipo, request)
        return None

    def get_portada_rutina(self, obj):
        """La foto, GIF o video propio de la rutina (no el de un ejercicio) y su video con IA."""
        return {
            "medio": _medio(obj.portada, obj.portada_tipo, self.context.get("request")),
            "generando": bool(obj.portada_generacion_id),
            "error_generacion": obj.portada_generacion_error,
        }

    def get_generando(self, obj):
        return bool(obj.portada_generacion_id) or any(ejercicio.generacion_id for ejercicio in obj.ejercicios)

    def get_ejercicios(self, obj):
        maquinas = self.context.get("maquinas", {})
        request = self.context.get("request")
        resultado = []
        for ejercicio in obj.ejercicios:
            maquina = maquinas.get(ejercicio.maquina_id)
            resultado.append({
                "clave": ejercicio.clave,
                "nombre": ejercicio.nombre,
                "maquina": None if maquina is None or maquina.eliminada else {
                    "identificador": maquina.identificador, "nombre": maquina.nombre,
                    "estado_texto": maquina.get_estado_display(), "disponible": maquina.disponible,
                    "con_foto": bool(maquina.foto),
                },
                "series": ejercicio.series,
                "repeticiones": ejercicio.repeticiones,
                "descanso_segundos": ejercicio.descanso_segundos,
                "medio": _medio(ejercicio.medio, ejercicio.medio_tipo, request),
                "generando": bool(ejercicio.generacion_id),
                "error_generacion": ejercicio.generacion_error,
            })
        return resultado
