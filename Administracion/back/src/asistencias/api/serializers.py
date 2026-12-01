"""Entrada y salida JSON de las asistencias. Validan forma y tipo; las reglas de negocio van en services.py."""
from django.utils import timezone
from rest_framework import serializers

from core.campos import FechaHoraUTCField, ListaField
from reportes.dominio.constantes import Rango

from asistencias.dominio.constantes import AYER, HOY, TAMANOS_PAGINA, Tipo


# Entrada
class RegistrarAsistenciaSerializer(serializers.Serializer):
    """
    El texto del pase QR que leyó el escáner (cámara o lector USB) o, sin pase, el DNI del socio; y la sede del
    escáner (solo la general la elige).
    """

    qr = serializers.CharField(max_length=200, trim_whitespace=True, required=False, allow_blank=True)
    dni = serializers.RegexField(r"^\d{8}$", required=False, allow_blank=True, error_messages={
        "invalid": "El DNI tiene 8 dígitos."})
    sede = serializers.CharField(max_length=120, required=False, allow_blank=True)

    def validate(self, attrs):
        if not attrs.get("qr") and not attrs.get("dni"):
            raise serializers.ValidationError({"qr": ["Escanea el pase del socio o ingresa su DNI."]})
        return attrs


class FiltrosAsistenciasSerializer(serializers.Serializer):
    """?fecha (AAAA-MM-DD, hoy por defecto), sede, pagina y por_pagina."""

    fecha = serializers.DateField(required=False, error_messages={"invalid": "Usa una fecha válida."})
    sede = serializers.CharField(max_length=120, required=False, allow_blank=True)
    pagina = serializers.IntegerField(min_value=1, required=False, default=1)
    por_pagina = serializers.ChoiceField(choices=[10, 20, 50], required=False, default=20,
                                         error_messages={"invalid_choice": "Muestra 10, 20 o 50 por página."})

    def validate_fecha(self, valor):
        if valor > timezone.localdate():
            raise serializers.ValidationError("La fecha no puede ser posterior a hoy.")
        return valor


class FiltrosMovimientosSerializer(serializers.Serializer):
    """
    ?rango (hoy, ayer, los de los reportes o personalizado con desde y hasta), sede (varias separadas por comas),
    tipo, busqueda y página.
    """

    rango = serializers.ChoiceField(choices=[(HOY, "Hoy"), (AYER, "Ayer"), *Rango.choices], required=False,
                                    default=HOY, error_messages={"invalid_choice": "Elige un rango de la lista."})
    desde = serializers.DateField(required=False, allow_null=True,
                                  error_messages={"invalid": "Ingresa una fecha válida."})
    hasta = serializers.DateField(required=False, allow_null=True,
                                  error_messages={"invalid": "Ingresa una fecha válida."})
    sede = ListaField(mensaje="Elige sedes de la lista.")
    tipo = serializers.ChoiceField(choices=Tipo.choices, required=False, allow_blank=True,
                                   error_messages={"invalid_choice": "Elige ingreso o salida."})
    busqueda = serializers.CharField(max_length=80, required=False, allow_blank=True, trim_whitespace=True)
    pagina = serializers.IntegerField(min_value=1, required=False, default=1)
    por_pagina = serializers.ChoiceField(choices=TAMANOS_PAGINA, required=False, default=TAMANOS_PAGINA[0],
                                         error_messages={"invalid_choice": "Muestra 10, 20 o 50 por página."})


# Salida (nunca expone el _id interno)
def _sede(sede):
    return {"identificador": sede.identificador, "nombre": sede.nombre} if sede else None


class AsistenciaSerializer(serializers.Serializer):
    """Contexto: "socios" y "sedes" (pk → objeto) de las filas."""

    fecha = FechaHoraUTCField(read_only=True)
    socio = serializers.SerializerMethodField()
    sede = serializers.SerializerMethodField()
    registrada_por = serializers.CharField(source="registrada_por_nombre", read_only=True)
    metodo = serializers.CharField(read_only=True)
    salida = FechaHoraUTCField(read_only=True)

    def get_socio(self, obj) -> dict | None:
        socio = self.context.get("socios", {}).get(obj.socio_id)
        if socio is None:
            return None
        return {"identificador": socio.identificador, "nombre_completo": socio.nombre_completo, "dni": socio.dni}

    def get_sede(self, obj) -> dict | None:
        return _sede(self.context.get("sedes", {}).get(obj.sede_id))


class MovimientoSerializer(serializers.Serializer):
    """Un ingreso o una salida del historial. Contexto: "socios" y "sedes" (pk → objeto) de las filas."""

    tipo = serializers.CharField(read_only=True)
    fecha = FechaHoraUTCField(read_only=True)
    socio = serializers.SerializerMethodField()
    sede = serializers.SerializerMethodField()
    plan = serializers.CharField(source="asistencia.plan_nombre", read_only=True)
    registrada_por = serializers.SerializerMethodField()
    metodo = serializers.SerializerMethodField()

    def get_socio(self, obj) -> dict | None:
        return AsistenciaSerializer(context=self.context).get_socio(obj["asistencia"])

    def get_sede(self, obj) -> dict | None:
        return _sede(self.context.get("sedes", {}).get(obj["asistencia"].sede_id))

    def get_registrada_por(self, obj) -> str:
        asistencia = obj["asistencia"]
        return asistencia.salida_por_nombre if obj["tipo"] == Tipo.SALIDA else asistencia.registrada_por_nombre

    def get_metodo(self, obj) -> str:
        asistencia = obj["asistencia"]
        return (asistencia.salida_metodo if obj["tipo"] == Tipo.SALIDA else asistencia.metodo) or "qr"


def _hora(momento) -> str:
    return f"{timezone.localtime(momento):%H:%M}"


class RegistroAsistenciaSerializer(serializers.Serializer):
    """Lo que muestra el escáner después de leer un pase (o un DNI)."""

    estado = serializers.CharField(read_only=True)  # registrada, salida_registrada o ya_registrada
    tipo = serializers.SerializerMethodField()  # lo último que quedó registrado: ingreso o salida
    mensaje = serializers.SerializerMethodField()
    fecha = serializers.SerializerMethodField()
    ingreso = serializers.SerializerMethodField()
    salida = serializers.SerializerMethodField()
    socio = serializers.SerializerMethodField()
    otra_sede = serializers.BooleanField(read_only=True)

    def get_tipo(self, obj) -> str:
        return Tipo.SALIDA if obj["asistencia"].salida else Tipo.INGRESO

    def get_mensaje(self, obj) -> str:
        nombre, asistencia = obj["socio"].nombre_completo, obj["asistencia"]
        if obj["estado"] == "salida_registrada":
            return f"Salida registrada: {nombre}."
        if obj["estado"] == "ya_registrada":
            if asistencia.salida:
                return f"{nombre} ya registró su ingreso y su salida hoy en esta sede."
            return f"{nombre} ya registró su ingreso a las {_hora(asistencia.fecha)}."
        return f"Asistencia registrada: {nombre}."

    def get_fecha(self, obj) -> str:
        asistencia = obj["asistencia"]
        return FechaHoraUTCField().to_representation(asistencia.salida or asistencia.fecha)

    def get_ingreso(self, obj) -> str:
        return FechaHoraUTCField().to_representation(obj["asistencia"].fecha)

    def get_salida(self, obj) -> str | None:
        salida = obj["asistencia"].salida
        return FechaHoraUTCField().to_representation(salida) if salida else None

    def get_socio(self, obj) -> dict:
        socio, contexto = obj["socio"], self.context
        return {
            "identificador": socio.identificador,
            "nombre_completo": socio.nombre_completo,
            "dni": socio.dni,
            "plan": socio.plan_nombre,
            "estado_detalle": contexto["estado_detalle"],
            "sede": _sede(contexto.get("sede_socio")),
        }
