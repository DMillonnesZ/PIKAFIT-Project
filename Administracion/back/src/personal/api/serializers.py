"""Entrada y salida JSON del módulo personal. Validan forma y tipo; las reglas de negocio van en services.py."""
from rest_framework import serializers

from core.campos import FechaHoraUTCField
from cuenta.aplicacion.alcance import cargo_de, es_general
from cuenta.dominio.roles import CARGOS_DEL_GIMNASIO

PATRON_NOMBRE = r"^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ' -]+$"


def _texto(campo, maximo=80):
    mensaje = f"Ingresa los {campo}."
    return serializers.RegexField(
        PATRON_NOMBRE,
        max_length=maximo,
        error_messages={
            "required": mensaje,
            "blank": mensaje,
            "invalid": f"Los {campo} solo pueden tener letras, espacios, apóstrofos y guiones.",
            "max_length": f"Los {campo} pueden tener como máximo {maximo} caracteres.",
        },
    )


DNI = {
    "required": "Ingresa el DNI.",
    "blank": "Ingresa el DNI.",
    "invalid": "El DNI tiene 8 dígitos.",
}
CARGO = {
    "required": "Elige el cargo.",
    "invalid_choice": "Elige un cargo válido.",
}


def _cargo():
    """Los cargos que registra la gerencia general (los recepcionistas los registra cada clínica)."""
    return serializers.ChoiceField(choices=[(cargo.value, cargo.label) for cargo in CARGOS_DEL_GIMNASIO],
                                   error_messages=CARGO)


# Entrada
class CrearPersonalSerializer(serializers.Serializer):
    nombres = _texto("nombres")
    apellidos = _texto("apellidos")
    dni = serializers.RegexField(r"^\d{8}$", error_messages=DNI)
    correo = serializers.EmailField(
        max_length=254,
        error_messages={"required": "Ingresa el correo.", "blank": "Ingresa el correo.",
                        "invalid": "Ingresa un correo electrónico válido."},
    )
    cargo = _cargo()
    # Identificador de la clínica (solo jefe de clínica)
    clinica = serializers.CharField(required=False, allow_null=True, allow_blank=True, max_length=120)
    # Identificador de la sede (solo jefe de sede: la gerencia general trabaja en la principal)
    sede = serializers.CharField(required=False, allow_null=True, allow_blank=True, max_length=120)

    def validate(self, attrs):
        attrs["nombres"] = " ".join(attrs["nombres"].split())
        attrs["apellidos"] = " ".join(attrs["apellidos"].split())
        return attrs


class EditarPersonalSerializer(serializers.Serializer):
    """Todos los campos son opcionales: solo cambia lo que se envía. El correo no se edita."""

    nombres = _texto("nombres")
    apellidos = _texto("apellidos")
    dni = serializers.RegexField(r"^\d{8}$", error_messages=DNI)
    cargo = _cargo()
    # Identificador de la clínica (solo jefe de clínica)
    clinica = serializers.CharField(required=False, allow_null=True, allow_blank=True, max_length=120)
    # Identificador de la sede (solo jefe de sede)
    sede = serializers.CharField(required=False, allow_null=True, allow_blank=True, max_length=120)

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        for campo in self.fields.values():
            campo.required = False

    def validate(self, attrs):
        for campo in ("nombres", "apellidos"):
            if campo in attrs:
                attrs[campo] = " ".join(attrs[campo].split())
        if not attrs:
            raise serializers.ValidationError("Indica al menos un dato para cambiar.")
        return attrs


class CambiarEstadoSerializer(serializers.Serializer):
    activo = serializers.BooleanField(
        error_messages={"required": "Indica si la cuenta queda activa.", "invalid": "Indica true o false."},
    )


# Salida (nunca expone el _id interno, el hash, version_sesion ni es_superusuario)
class PersonalSerializer(serializers.Serializer):
    """
    Contexto: sedes, clinicas y principal (personal.aplicacion.services.referencias). Con solo_lectura (un jefe de
    sede consultando) no van el DNI ni el último acceso: no los necesita para ubicar a cada jefe.
    """

    identificador = serializers.CharField(read_only=True)
    nombres = serializers.CharField(read_only=True)
    apellidos = serializers.CharField(read_only=True)
    correo = serializers.EmailField(read_only=True)
    dni = serializers.CharField(read_only=True)
    rol = serializers.CharField(read_only=True)
    cargo = serializers.SerializerMethodField()
    clinica = serializers.SerializerMethodField()
    estado = serializers.CharField(read_only=True)
    ultimo_acceso = FechaHoraUTCField(source="last_login", read_only=True)
    fecha_creacion = FechaHoraUTCField(read_only=True)

    sede = serializers.SerializerMethodField()

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        if self.context.get("solo_lectura"):
            for campo in ("dni", "ultimo_acceso"):
                self.fields.pop(campo)

    def get_cargo(self, obj):
        return cargo_de(obj).value

    def get_clinica(self, obj):
        """{identificador, nombre} de su clínica, o null. Las clínicas llegan en el contexto (una consulta)."""
        clinica = self.context.get("clinicas", {}).get(obj.clinica_id) if obj.clinica_id else None
        if clinica is None:
            return None
        return {"identificador": clinica.identificador, "nombre": clinica.nombre}

    def get_sede(self, obj):
        """
        {identificador, nombre, principal} de su sede, o null. La del gerente general es la principal. Las sedes llegan
        en el contexto (una consulta).
        """
        if es_general(obj):
            sede = self.context.get("principal")
        else:
            sede = self.context.get("sedes", {}).get(obj.sede_id) if obj.sede_id else None
        if sede is None:
            return None
        return {"identificador": sede.identificador, "nombre": sede.nombre, "principal": sede.principal}
