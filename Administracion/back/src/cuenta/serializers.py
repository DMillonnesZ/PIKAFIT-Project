"""Entrada y salida JSON del módulo cuenta. Validan forma y tipo; las reglas de negocio van en services.py."""
from rest_framework import serializers

from core.campos import FechaHoraUTCField

from .alcance import es_general, sede_principal

CORREO_ERRORES = {
    "required": "Ingresa tu correo electrónico.",
    "blank": "Ingresa tu correo electrónico.",
    "invalid": "Ingresa un correo electrónico válido.",
}


# Entrada
class IniciarSesionSerializer(serializers.Serializer):
    correo = serializers.EmailField(error_messages=CORREO_ERRORES)
    contrasena = serializers.CharField(
        write_only=True, trim_whitespace=False, max_length=128,
        error_messages={"required": "Ingresa tu contraseña.",
                        "blank": "Ingresa tu contraseña."},
    )


class RenovarSesionSerializer(serializers.Serializer):
    token_renovacion = serializers.CharField(
        error_messages={"required": "El token de renovación es obligatorio.",
                        "blank": "El token de renovación es obligatorio."},
    )


class SolicitarRecuperacionSerializer(serializers.Serializer):
    correo = serializers.EmailField(error_messages=CORREO_ERRORES)


class VerificarCodigoSerializer(serializers.Serializer):
    correo = serializers.EmailField(error_messages=CORREO_ERRORES)
    codigo = serializers.RegexField(
        r"^\d{6}$",
        error_messages={"required": "Ingresa el código que recibiste por correo.",
                        "blank": "Ingresa el código que recibiste por correo.",
                        "invalid": "El código tiene 6 dígitos."},
    )


class RestablecerContrasenaSerializer(serializers.Serializer):
    token_restablecimiento = serializers.CharField(
        error_messages={"required": "Falta la autorización para cambiar la contraseña. Verifica el código primero.",
                        "blank": "Falta la autorización para cambiar la contraseña. Verifica el código primero."},
    )
    nueva_contrasena = serializers.CharField(
        write_only=True, trim_whitespace=False, max_length=128,
        error_messages={"required": "Ingresa la nueva contraseña.",
                        "blank": "Ingresa la nueva contraseña."},
    )


# Salida (nunca expone el _id interno, el hash, version_sesion ni es_superusuario)
class AdministradorSerializer(serializers.Serializer):
    identificador = serializers.CharField(read_only=True)
    correo = serializers.EmailField(read_only=True)
    nombres = serializers.CharField(read_only=True)
    apellidos = serializers.CharField(read_only=True)
    rol = serializers.CharField(read_only=True)
    organizacion = serializers.SerializerMethodField()
    ultimo_acceso = FechaHoraUTCField(source="last_login", read_only=True)

    def get_organizacion(self, obj):
        if obj.clinica_id:
            from clinicas.services import resumen_de  # import tardío: clinicas también usa cuenta

            return {"tipo": "clinica", "clinica_id": str(obj.clinica_id), "clinica": resumen_de(obj.clinica_id)}
        # Gimnasio: alcance general (sede principal o sin sede) o de una sede; el front arma el menú con esto
        principal = sede_principal()
        sede = None
        if obj.sede_id:
            from sedes.models import Sede  # import tardío: sedes también usa cuenta

            encontrada = Sede.objects.filter(pk=obj.sede_id, eliminada=False).first()
            if encontrada:
                sede = {"identificador": encontrada.identificador, "nombre": encontrada.nombre,
                        "principal": encontrada.principal}
        return {
            "tipo": "gimnasio",
            "clinica_id": None,
            "alcance": "general" if es_general(obj, principal) else "sede",
            "sede": sede,
        }