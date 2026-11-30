"""Entrada y salida JSON del módulo socios. Validan forma y tipo; las reglas de negocio van en services.py."""
from django.utils import timezone
from rest_framework import serializers

from core.campos import FORMATO_FECHA_HORA_UTC, FechaHoraUTCField
from personal.api.serializers import DNI, _texto
from sedes.api.serializers import TelefonoField

from socios.dominio import estados
from socios.dominio.estados import Estado
from socios.persistencia.cuenta_app import EstadoCuenta

CORREO = {
    "required": "Ingresa el correo del socio.",
    "blank": "Ingresa el correo del socio.",
    "invalid": "Ingresa un correo electrónico válido.",
}


def _identificador(campo, requerido=True):
    mensaje = {"sede": "Elige la sede.", "plan": "Elige el plan."}[campo]
    return serializers.CharField(
        max_length=120, required=requerido, allow_blank=not requerido, allow_null=not requerido,
        error_messages={"required": mensaje, "blank": mensaje, "null": mensaje},
    )


def _limpiar_datos(attrs):
    for campo in ("nombres", "apellidos"):
        if campo in attrs:
            attrs[campo] = " ".join(attrs[campo].split())
    if "correo" in attrs:
        attrs["correo"] = attrs["correo"].strip().lower()
    return attrs


class _DatosSocio(serializers.Serializer):
    nombres = _texto("nombres")
    apellidos = _texto("apellidos")
    dni = serializers.RegexField(r"^\d{8}$", error_messages=DNI)
    correo = serializers.EmailField(max_length=254, error_messages=CORREO)
    telefono = TelefonoField(max_length=15, required=False, allow_blank=True)


class _DatosMembresia(serializers.Serializer):
    """Solo el plan: el inicio lo pone el sistema y el fin, la duración del plan."""

    plan = _identificador("plan")


class CrearSocioSerializer(_DatosSocio, _DatosMembresia):
    """
    Alta con su primera membresía, que empieza el día del registro (las fechas no se envían). Un jefe de sede no
    elige sede: va la suya.
    """

    sede = _identificador("sede", requerido=False)

    def validate(self, attrs):
        return _limpiar_datos(attrs)


EDITABLES = ("correo", "telefono")


class EditarSocioSerializer(serializers.Serializer):
    """
    Solo el correo y el teléfono, y solo lo enviado. Nombres, apellidos, DNI y sede quedan como se registraron; la
    membresía no se edita: se renueva.
    """

    correo = serializers.EmailField(max_length=254, required=False, error_messages=CORREO)
    telefono = TelefonoField(max_length=15, required=False, allow_blank=True)

    def validate(self, attrs):
        otros = set(self.initial_data) - set(EDITABLES)
        if otros:
            raise serializers.ValidationError("Del socio solo se pueden cambiar el correo y el teléfono.")
        if not attrs:
            raise serializers.ValidationError("Indica al menos un dato para cambiar.")
        return _limpiar_datos(attrs)


class RenovarMembresiaSerializer(_DatosMembresia):
    """Empieza al día siguiente del fin de la membresía actual o, si ya venció, hoy."""


class CambiarEstadoSocioSerializer(serializers.Serializer):
    activo = serializers.BooleanField(
        error_messages={"required": "Indica si la cuenta queda activa.", "invalid": "Indica true o false."},
    )


class FiltrosSociosSerializer(serializers.Serializer):
    """Parámetros: ?pagina, por_pagina, busqueda, estado, asistencia, plan, sede, alta_desde y alta_hasta."""

    pagina = serializers.IntegerField(min_value=1, required=False, default=1)
    por_pagina = serializers.ChoiceField(choices=[10, 20, 50], required=False, default=10,
                                         error_messages={"invalid_choice": "Muestra 10, 20 o 50 por página."})
    busqueda = serializers.CharField(max_length=100, required=False, allow_blank=True, default="")
    estado = serializers.ChoiceField(choices=Estado.choices, required=False, allow_blank=True,
                                     error_messages={"invalid_choice": "Elige un estado de la lista."})
    asistencia = serializers.ChoiceField(choices=[("sin_asistir", "Sin asistir")], required=False, allow_blank=True,
                                         error_messages={"invalid_choice": "Elige una opción de la lista."})
    plan = serializers.CharField(max_length=120, required=False, allow_blank=True)
    sede = serializers.CharField(max_length=120, required=False, allow_blank=True)
    alta_desde = serializers.DateField(required=False, error_messages={"invalid": "Usa una fecha válida."})
    alta_hasta = serializers.DateField(required=False, error_messages={"invalid": "Usa una fecha válida."})

    def validate(self, attrs):
        desde, hasta = attrs.get("alta_desde"), attrs.get("alta_hasta")
        hoy = timezone.localdate()
        if desde and desde > hoy:
            raise serializers.ValidationError({"alta_desde": ["La fecha inicial no puede ser posterior a hoy."]})
        if hasta and hasta > hoy:
            raise serializers.ValidationError({"alta_hasta": ["La fecha final no puede ser posterior a hoy."]})
        if desde and hasta and desde > hasta:
            mensaje = "La fecha final debe ser igual o posterior a la inicial."
            raise serializers.ValidationError({"alta_hasta": [mensaje]})
        attrs["busqueda"] = " ".join(attrs["busqueda"].split())
        return attrs


def _iso(fecha):
    return fecha.strftime(FORMATO_FECHA_HORA_UTC) if fecha else None


# Salida (nunca expone el _id interno)
class SocioSerializer(serializers.Serializer):
    """Contexto: "hoy", "dias_aviso", "dias_inactividad", "sedes" y "planes" (pk → objeto), sin consultar por fila."""

    identificador = serializers.CharField(read_only=True)
    nombres = serializers.CharField(read_only=True)
    apellidos = serializers.CharField(read_only=True)
    nombre_completo = serializers.CharField(read_only=True)
    dni = serializers.CharField(read_only=True)
    correo = serializers.EmailField(read_only=True)
    telefono = serializers.CharField(read_only=True)
    sede = serializers.SerializerMethodField()
    membresia = serializers.SerializerMethodField()
    estado = serializers.SerializerMethodField()
    estado_detalle = serializers.SerializerMethodField()
    activo = serializers.BooleanField(read_only=True)
    fecha_alta = FechaHoraUTCField(source="fecha_creacion", read_only=True)
    cuenta_app = serializers.SerializerMethodField()
    ultima_asistencia = FechaHoraUTCField(read_only=True)
    asistencia_detalle = serializers.SerializerMethodField()
    sin_asistir = serializers.SerializerMethodField()

    def get_sede(self, obj):
        sede = self.context.get("sedes", {}).get(obj.sede_id)
        if sede is None:
            return None
        return {"identificador": sede.identificador, "nombre": sede.nombre}

    def get_membresia(self, obj):
        plan = self.context.get("planes", {}).get(obj.plan_id)
        return {
            "plan": {"identificador": plan.identificador if plan else None, "nombre": obj.plan_nombre},
            "fecha_inicio": obj.fecha_inicio.isoformat(),
            "fecha_fin": obj.fecha_fin.isoformat(),
            "dias_restantes": (obj.fecha_fin - self.context["hoy"]).days,
        }

    def get_estado(self, obj) -> str:
        return estados.de(obj, self.context["hoy"], self.context["dias_aviso"]).value

    def get_estado_detalle(self, obj) -> str:
        return estados.detalle(obj, self.context["hoy"], self.context["dias_aviso"])

    def get_asistencia_detalle(self, obj) -> str:
        return estados.detalle_asistencia(obj, self.context["hoy"])

    def get_sin_asistir(self, obj) -> bool:
        """Más días sin venir que el parámetro "Inactividad del socio" (contexto "dias_inactividad")."""
        return estados.sin_asistir(obj, self.context["hoy"], self.context["dias_inactividad"])

    def get_cuenta_app(self, obj):
        """
        Si ya activó su cuenta (web y app): activa, pendiente, codigo_vencido, enviando o sin_codigo. "reenviable": el panel
        puede enviarle un código nuevo (cuenta del socio activa, cuenta sin activar y ningún envío en curso).
        """
        cuenta = self.context.get("cuentas_app", {}).get(obj.pk)
        if cuenta is None:
            return None
        return {
            "estado": cuenta["estado"],
            "estado_texto": cuenta["estado_texto"],
            "codigo_vence": _iso(cuenta["codigo_vence"]),
            "activada": _iso(cuenta["activada"]),
            "reenviable": obj.activo and cuenta["estado"] not in (EstadoCuenta.ACTIVA, EstadoCuenta.ENVIANDO),
        }


class MembresiaSerializer(serializers.Serializer):
    plan = serializers.CharField(source="plan_nombre", read_only=True)
    precio = serializers.DecimalField(max_digits=8, decimal_places=2, read_only=True)
    precio_texto = serializers.CharField(read_only=True)
    duracion_texto = serializers.CharField(read_only=True)
    fecha_inicio = serializers.DateField(read_only=True)
    fecha_fin = serializers.DateField(read_only=True)
    tipo = serializers.CharField(read_only=True)
    tipo_texto = serializers.CharField(source="get_tipo_display", read_only=True)
    registrada_por = serializers.CharField(source="registrada_por_nombre", read_only=True)
    fecha_registro = FechaHoraUTCField(read_only=True)


class DetalleSocioSerializer(SocioSerializer):
    """Detalle: además, el historial de membresías y desde cuándo empezaría una renovación."""

    membresias = serializers.SerializerMethodField()
    renovacion_inicio = serializers.SerializerMethodField()

    def get_membresias(self, obj):
        return MembresiaSerializer(self.context.get("membresias", []), many=True).data

    def get_renovacion_inicio(self, obj) -> str:
        return self.context["renovacion_inicio"].isoformat()
