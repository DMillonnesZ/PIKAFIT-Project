"""Entrada y salida JSON de las asistencias. Validan forma y tipo; las reglas de negocio van en services.py."""
from rest_framework import serializers

from core.campos import FechaHoraUTCField


# Entrada
class RegistrarAsistenciaSerializer(serializers.Serializer):
    """Lo que escribe el lector (como un teclado) al leer el pase, y la sede del lector (solo la general la elige)."""

    qr = serializers.CharField(max_length=200, trim_whitespace=True, error_messages={
        "required": "Lee el pase del socio.", "blank": "Lee el pase del socio."})
    sede = serializers.CharField(max_length=120, required=False, allow_blank=True)


class FiltrosAsistenciasSerializer(serializers.Serializer):
    """?fecha (AAAA-MM-DD, hoy por defecto), sede, pagina y por_pagina."""

    fecha = serializers.DateField(required=False, error_messages={"invalid": "Usa una fecha válida."})
    sede = serializers.CharField(max_length=120, required=False, allow_blank=True)
    pagina = serializers.IntegerField(min_value=1, required=False, default=1)
    por_pagina = serializers.ChoiceField(choices=[10, 20, 50], required=False, default=20,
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

    def get_socio(self, obj) -> dict | None:
        socio = self.context.get("socios", {}).get(obj.socio_id)
        if socio is None:
            return None
        return {"identificador": socio.identificador, "nombre_completo": socio.nombre_completo, "dni": socio.dni}

    def get_sede(self, obj) -> dict | None:
        return _sede(self.context.get("sedes", {}).get(obj.sede_id))


class RegistroAsistenciaSerializer(serializers.Serializer):
    """Lo que muestra la pantalla del lector después de leer un pase."""

    estado = serializers.CharField(read_only=True)  # registrada o ya_registrada
    mensaje = serializers.SerializerMethodField()
    fecha = serializers.SerializerMethodField()
    socio = serializers.SerializerMethodField()
    otra_sede = serializers.BooleanField(read_only=True)

    def get_mensaje(self, obj) -> str:
        nombre = obj["socio"].nombre_completo
        if obj["estado"] == "ya_registrada":
            return f"{nombre} ya registró su asistencia hoy en esta sede."
        return f"Asistencia registrada: {nombre}."

    def get_fecha(self, obj) -> str:
        return FechaHoraUTCField().to_representation(obj["asistencia"].fecha)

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
