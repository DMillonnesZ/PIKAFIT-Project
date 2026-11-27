"""Entrada y salida JSON del módulo reportes. Validan forma y tipo; las reglas van en services.py y rango.py."""
from rest_framework import serializers

from bitacora.persistencia.models import TipoEvento
from core.campos import FechaHoraUTCField
from socios.dominio.estados import Estado

from reportes.dominio.actividad import Modulo
from reportes.dominio.constantes import TAMANOS_DESCARGAS, TAMANOS_PAGINA, Formato, Rango, Tipo


class _Rango(serializers.Serializer):
    rango = serializers.ChoiceField(choices=Rango.choices, required=False, default=Rango.TREINTA_DIAS,
                                    error_messages={"invalid_choice": "Elige un rango de fechas de la lista."})
    desde = serializers.DateField(required=False, allow_null=True,
                                  error_messages={"invalid": "Ingresa una fecha válida."})
    hasta = serializers.DateField(required=False, allow_null=True,
                                  error_messages={"invalid": "Ingresa una fecha válida."})
    sede = serializers.CharField(max_length=120, required=False, allow_blank=True)
    # Solo Asistencias: el plan (identificador) y el estado del socio de hoy
    plan = serializers.CharField(max_length=120, required=False, allow_blank=True)
    estado = serializers.ChoiceField(choices=Estado.choices, required=False, allow_blank=True,
                                     error_messages={"invalid_choice": "Elige un estado de la lista."})
    # Solo Actividad (la bitácora): módulo, acción, quién la hizo (código de su cuenta) y el registro afectado
    modulo = serializers.ChoiceField(choices=Modulo.choices, required=False, allow_blank=True,
                                     error_messages={"invalid_choice": "Elige un módulo de la lista."})
    accion = serializers.ChoiceField(choices=TipoEvento.choices, required=False, allow_blank=True,
                                     error_messages={"invalid_choice": "Elige una acción de la lista."})
    responsable = serializers.CharField(max_length=40, required=False, allow_blank=True)
    registro = serializers.CharField(max_length=120, required=False, allow_blank=True)


class FiltrosReporteSerializer(_Rango):
    """?rango (o desde y hasta con rango=personalizado), sede, pagina y por_pagina de la tabla."""

    pagina = serializers.IntegerField(min_value=1, required=False, default=1)
    por_pagina = serializers.ChoiceField(choices=TAMANOS_PAGINA, required=False, default=TAMANOS_PAGINA[0],
                                         error_messages={"invalid_choice": "Muestra 10, 20 o 50 por página."})


class GenerarReporteSerializer(_Rango):
    tipo = serializers.ChoiceField(choices=Tipo.choices, error_messages={
        "required": "Elige el reporte.", "invalid_choice": "Elige un reporte de la lista."})
    formato = serializers.ChoiceField(choices=Formato.choices, error_messages={
        "required": "Elige el formato.", "invalid_choice": "Elige Excel o PDF."})


class PaginaDescargasSerializer(serializers.Serializer):
    pagina = serializers.IntegerField(min_value=1, required=False, default=1)
    por_pagina = serializers.ChoiceField(choices=TAMANOS_DESCARGAS, required=False, default=TAMANOS_DESCARGAS[0])


class ReporteGeneradoSerializer(serializers.Serializer):
    identificador = serializers.CharField(read_only=True)
    tipo = serializers.CharField(read_only=True)
    tipo_texto = serializers.CharField(source="get_tipo_display", read_only=True)
    formato = serializers.CharField(read_only=True)
    formato_texto = serializers.CharField(source="get_formato_display", read_only=True)
    nombre = serializers.CharField(read_only=True)
    rango_texto = serializers.SerializerMethodField()
    sede = serializers.CharField(source="sede_nombre", read_only=True)
    tamano_texto = serializers.SerializerMethodField()
    generado_por = serializers.CharField(source="generado_por_nombre", read_only=True)
    fecha = FechaHoraUTCField(read_only=True)

    def get_rango_texto(self, obj):
        if not obj.desde or not obj.hasta:
            return "Estado del día"
        return f"{obj.desde:%d/%m/%Y} – {obj.hasta:%d/%m/%Y}"

    def get_tamano_texto(self, obj):
        from reportes.aplicacion.services import formato_tamano

        return formato_tamano(obj.tamano)
