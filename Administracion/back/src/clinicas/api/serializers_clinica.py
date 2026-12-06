"""Entrada JSON de lo que usa el personal de la clínica (recepción, su clínica y sus recepcionistas)."""
from django.utils import timezone
from rest_framework import serializers

from personal.api.serializers import DNI, _texto
from sedes.api.serializers import TelefonoField

from clinicas.api.serializers import HorarioField, RequisitosField


class FiltroPendientesSerializer(serializers.Serializer):
    """?dni, pagina, por_pagina: la lista muestra las primeras 3 y, desplegada, 8 por página."""

    dni = serializers.CharField(max_length=8, required=False, allow_blank=True, default="")
    pagina = serializers.IntegerField(min_value=1, required=False, default=1)
    por_pagina = serializers.ChoiceField(choices=[3, 8], required=False, default=8,
                                         error_messages={"invalid_choice": "Muestra 3 u 8 por página."})


class FiltrosHistorialSerializer(serializers.Serializer):
    """?desde, hasta (solo el jefe de la clínica; el recepcionista ve hoy), dni, pagina, por_pagina."""

    desde = serializers.DateField(required=False, error_messages={"invalid": "Usa una fecha válida."})
    hasta = serializers.DateField(required=False, error_messages={"invalid": "Usa una fecha válida."})
    dni = serializers.CharField(max_length=8, required=False, allow_blank=True, default="")
    pagina = serializers.IntegerField(min_value=1, required=False, default=1)
    por_pagina = serializers.ChoiceField(choices=[10, 20, 50], required=False, default=20,
                                         error_messages={"invalid_choice": "Muestra 10, 20 o 50 por página."})

    def validate(self, attrs):
        desde, hasta = attrs.get("desde"), attrs.get("hasta")
        hoy = timezone.localdate()
        if hasta and hasta > hoy:
            raise serializers.ValidationError({"hasta": ["La fecha final no puede ser posterior a hoy."]})
        if desde and desde > hoy:
            raise serializers.ValidationError({"desde": ["La fecha inicial no puede ser posterior a hoy."]})
        if desde and hasta and desde > hasta:
            raise serializers.ValidationError({"hasta": ["La fecha final debe ser igual o posterior a la inicial."]})
        return attrs


class FiltroPanelSerializer(serializers.Serializer):
    """?dias: periodo de las estadísticas del Inicio del jefe de la clínica (hoy incluido)."""

    dias = serializers.ChoiceField(choices=[7, 30, 90], required=False, default=7,
                                   error_messages={"invalid_choice": "Elige 7, 30 o 90 días."})


class EditarMiClinicaSerializer(serializers.Serializer):
    """Lo que cambia el jefe de la clínica; solo cambia lo que se envía."""

    telefono = TelefonoField(max_length=20, required=False, error_messages={"blank": "Ingresa el teléfono."})
    correo = serializers.EmailField(required=False, allow_blank=True, max_length=254,
                                    error_messages={"invalid": "Ingresa un correo electrónico válido."})
    horario = HorarioField(required=False)
    requisitos = RequisitosField(required=False)

    def validate(self, attrs):
        if not attrs:
            raise serializers.ValidationError("Indica al menos un dato para cambiar.")
        return attrs


class CrearRecepcionistaSerializer(serializers.Serializer):
    nombres = _texto("nombres")
    apellidos = _texto("apellidos")
    dni = serializers.RegexField(r"^\d{8}$", error_messages=DNI)
    correo = serializers.EmailField(max_length=254, error_messages={
        "required": "Ingresa el correo.", "blank": "Ingresa el correo.",
        "invalid": "Ingresa un correo electrónico válido."})


class EditarRecepcionistaSerializer(serializers.Serializer):
    """Solo sus datos personales; el correo, el rol y la clínica no se cambian aquí."""

    nombres = _texto("nombres")
    apellidos = _texto("apellidos")
    dni = serializers.RegexField(r"^\d{8}$", error_messages=DNI)

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        for campo in self.fields.values():
            campo.required = False

    def validate(self, attrs):
        if not attrs:
            raise serializers.ValidationError("Indica al menos un dato para cambiar.")
        return attrs
