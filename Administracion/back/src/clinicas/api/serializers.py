"""Entrada y salida JSON del módulo clínicas. Validan forma y tipo; las reglas de negocio van en services.py."""
from datetime import datetime

from django.utils import timezone
from rest_framework import serializers

from core.campos import FechaHoraUTCField
from sedes.api.serializers import TelefonoField, _texto, campo_departamento, validar_ubicacion

from clinicas.dominio import horarios, ruc
from clinicas.dominio.constantes import DIAS, LARGO_REQUISITO, MAXIMO_REQUISITOS, PASO_QR

FORMATO_HORA = "%H:%M"


class RucField(serializers.CharField):
    """RUC de 11 dígitos con prefijo y dígito verificador válidos (no consulta a SUNAT)."""

    def to_internal_value(self, data):
        texto = "".join(super().to_internal_value(data).split())
        if not ruc.es_valido(texto):
            raise serializers.ValidationError("Ingresa un RUC válido de 11 dígitos.")
        return texto


def _hora_valida(texto) -> bool:
    try:
        datetime.strptime(texto, FORMATO_HORA)
    except (TypeError, ValueError):
        return False
    return True


class HorarioField(serializers.Field):
    """
    Los 7 días en orden (lunes a domingo): {"dia", "abierto", "apertura", "cierre"}.
    Un día cerrado se guarda sin horas. Al menos un día debe atender.
    """

    default_error_messages = {
        "invalid": "Indica el horario de los 7 días de la semana.",
        "required": "Indica el horario de atención.",
    }

    def to_internal_value(self, data):
        if not isinstance(data, list) or len(data) != len(DIAS):
            self.fail("invalid")
        resultado = []
        for dia, valor in zip(DIAS, data):
            if not isinstance(valor, dict) or valor.get("dia") != dia or not isinstance(valor.get("abierto"), bool):
                self.fail("invalid")
            if not valor["abierto"]:
                resultado.append({"dia": dia, "abierto": False, "apertura": "", "cierre": ""})
                continue
            apertura, cierre = valor.get("apertura"), valor.get("cierre")
            if not _hora_valida(apertura) or not _hora_valida(cierre):
                raise serializers.ValidationError(f"Indica la hora de apertura y cierre del {horarios.nombre(dia)}.")
            if apertura >= cierre:
                raise serializers.ValidationError(
                    f"El {horarios.nombre(dia)} la hora de cierre debe ser después de la apertura."
                )
            resultado.append({"dia": dia, "abierto": True, "apertura": apertura, "cierre": cierre})
        if not any(dia["abierto"] for dia in resultado):
            raise serializers.ValidationError("Marca al menos un día de atención.")
        return resultado

    def to_representation(self, value):
        return value


class RequisitosField(serializers.ListField):
    """Requisitos de la guía, sin espacios de más ni repetidos."""

    def __init__(self, **kwargs):
        super().__init__(
            child=serializers.CharField(max_length=LARGO_REQUISITO, error_messages={
                "blank": "Un requisito no puede estar vacío.",
                "max_length": f"Cada requisito puede tener como máximo {LARGO_REQUISITO} caracteres."}),
            max_length=MAXIMO_REQUISITOS,
            error_messages={"max_length": f"La guía puede tener como máximo {MAXIMO_REQUISITOS} requisitos."},
            **kwargs,
        )

    def to_internal_value(self, data):
        requisitos = [" ".join(texto.split()) for texto in super().to_internal_value(data)]
        claves = [texto.lower() for texto in requisitos]
        if len(set(claves)) != len(claves):
            raise serializers.ValidationError("Hay requisitos repetidos.")
        return requisitos


class _AfiliacionClinica(serializers.Serializer):
    """Lo que registra y mantiene la gerencia general: quién es la clínica y dónde está."""

    nombre = _texto("el nombre de la clínica", 100)
    ruc = RucField(max_length=20, error_messages={"required": "Ingresa el RUC.", "blank": "Ingresa el RUC."})
    descripcion = _texto("una descripción", 300, requerido=False)
    direccion = _texto("la dirección", 150)
    departamento = campo_departamento()
    provincia = _texto("la provincia", 60)
    distrito = _texto("el distrito", 60)
    latitud = serializers.FloatField(required=False, allow_null=True, min_value=-90, max_value=90)
    longitud = serializers.FloatField(required=False, allow_null=True, min_value=-180, max_value=180)

    def validate(self, attrs):
        validar_ubicacion(attrs)
        return attrs


class CrearClinicaSerializer(_AfiliacionClinica):
    """Al afiliarla también van su contacto, horario y guía: la web y la app del socio los muestran desde el primer día."""

    telefono = TelefonoField(max_length=20, error_messages={"required": "Ingresa el teléfono.",
                                                            "blank": "Ingresa el teléfono."})
    correo = serializers.EmailField(required=False, allow_blank=True, max_length=254,
                                    error_messages={"invalid": "Ingresa un correo electrónico válido."})
    horario = HorarioField()
    requisitos = RequisitosField(required=False)


# Lo que después de afiliarla solo cambia la propia clínica (clinica/api/serializers_clinica.EditarMiClinicaSerializer)
CAMPOS_DE_LA_CLINICA = ("telefono", "correo", "horario", "requisitos")
MENSAJE_CAMPO_DE_LA_CLINICA = "El contacto, el horario y la guía los mantiene la propia clínica desde su panel."


class EditarClinicaSerializer(_AfiliacionClinica):
    """Solo cambia lo que se envía, y solo la afiliación."""

    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        for campo in self.fields.values():
            campo.required = False

    def validate(self, attrs):
        ajenos = [campo for campo in CAMPOS_DE_LA_CLINICA if campo in self.initial_data]
        if ajenos:
            raise serializers.ValidationError({campo: [MENSAJE_CAMPO_DE_LA_CLINICA] for campo in ajenos})
        if not attrs:
            raise serializers.ValidationError("Indica al menos un dato para cambiar.")
        return super().validate(attrs)


class CambiarEstadoClinicaSerializer(serializers.Serializer):
    activa = serializers.BooleanField(error_messages={"required": "Indica si la clínica queda activa."})


class FotoClinicaSerializer(serializers.Serializer):
    foto = serializers.FileField(error_messages={"required": "Elige una foto.", "empty": "La foto está vacía.",
                                                 "invalid": "Elige una foto."})


# Salida
class ClinicaSerializer(serializers.Serializer):
    identificador = serializers.CharField(read_only=True)
    nombre = serializers.CharField(read_only=True)
    ruc = serializers.CharField(read_only=True)
    descripcion = serializers.CharField(read_only=True)
    direccion = serializers.CharField(read_only=True)
    departamento = serializers.CharField(read_only=True)
    provincia = serializers.CharField(read_only=True)
    distrito = serializers.CharField(read_only=True)
    latitud = serializers.FloatField(read_only=True)
    longitud = serializers.FloatField(read_only=True)
    telefono = serializers.CharField(read_only=True)
    correo = serializers.CharField(read_only=True)
    horario = HorarioField(read_only=True)
    horario_resumen = serializers.SerializerMethodField()
    requisitos = serializers.ListField(child=serializers.CharField(), read_only=True)
    guia = serializers.SerializerMethodField()
    activa = serializers.BooleanField(read_only=True)
    # Si atiende en este momento según su horario (hora de Lima); el socio la ve "sin servicio" si no
    abierta_ahora = serializers.SerializerMethodField()
    # Si está cerrada: "Abre hoy a las 08:00" (vacío si atiende ahora)
    proxima_apertura = serializers.SerializerMethodField()
    foto_url = serializers.SerializerMethodField()
    # Solo para el personal del gimnasio: sus jefes y cuántos recepcionistas tiene (null para otros)
    jefes = serializers.SerializerMethodField()
    recepcionistas = serializers.SerializerMethodField()
    fecha_creacion = FechaHoraUTCField(read_only=True)

    def get_horario_resumen(self, obj):
        return horarios.resumen(obj.horario)

    def get_abierta_ahora(self, obj):
        return horarios.abierta(obj.horario, timezone.localtime())

    def get_proxima_apertura(self, obj):
        return horarios.proxima_apertura(obj.horario, timezone.localtime())

    def get_guia(self, obj):
        """Lo que ve el socio: el paso del QR siempre primero y luego los requisitos de la clínica."""
        return [PASO_QR, *obj.requisitos]

    def get_foto_url(self, obj):
        if not obj.foto:
            return None
        ruta = f"/api/v1/archivos/clinicas/{obj.foto}"
        request = self.context.get("request")
        return request.build_absolute_uri(ruta) if request else ruta

    def _personal(self, obj):
        personal = self.context.get("personal")
        return None if personal is None else personal.get(obj.pk, {"jefes": [], "recepcionistas": 0})

    def get_jefes(self, obj):
        personal = self._personal(obj)
        return None if personal is None else personal["jefes"]

    def get_recepcionistas(self, obj):
        personal = self._personal(obj)
        return None if personal is None else personal["recepcionistas"]
