"""Capa HTTP del módulo cuenta: recibe, valida con el serializer, delega en services y responde."""
from django.conf import settings
from drf_spectacular.types import OpenApiTypes
from drf_spectacular.utils import extend_schema
from rest_framework import status
from rest_framework.permissions import AllowAny, IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView

from core.red import ip_cliente
from cuenta.api.limites import LimitePorIp
from cuenta.aplicacion import services
from cuenta.api.serializers import (
    AdministradorSerializer,
    IniciarSesionSerializer,
    RenovarSesionSerializer,
    RestablecerContrasenaSerializer,
    SolicitarRecuperacionSerializer,
    VerificarCodigoSerializer,
)

SEGUNDOS_ACCESO = int(settings.SIMPLE_JWT["ACCESS_TOKEN_LIFETIME"].total_seconds())
MENSAJE_RECUPERACION = (
    "Si el correo pertenece a una cuenta activa, te enviaremos un código de 6 dígitos para restablecer tu contraseña."
)


# Utilidades internas
def _validar(serializer_class, request) -> dict:
    """Valida el cuerpo de la petición con el serializer indicado y devuelve los datos limpios."""
    serializer = serializer_class(data=request.data)
    serializer.is_valid(raise_exception=True)
    return dict(serializer.validated_data)


# Sesión
class SesionView(APIView):
    """
    POST   /api/v1/auth/sesion   Inicia sesión (público, con límite de intentos por IP).
    GET    /api/v1/auth/sesion   Datos y rol de la cuenta con sesión activa (requiere token).
    DELETE /api/v1/auth/sesion   Cierra la sesión (requiere token).
    """

    # Límite definido en settings.REST_FRAMEWORK["DEFAULT_THROTTLE_RATES"]
    throttle_scope = "inicio_sesion"

    def get_authenticators(self):
        # request es None cuando drf-spectacular arma la documentación (sin petición real)
        if self.request is not None and self.request.method == "POST":
            return []
        return super().get_authenticators()

    def get_permissions(self):
        if self.request.method == "POST":
            return [AllowAny()]
        return [IsAuthenticated()]

    def get_throttles(self):
        # Solo el inicio de sesión tiene límite; consultar o cerrar la sesión no
        if self.request.method == "POST":
            return [LimitePorIp()]
        return []

    @extend_schema(
        summary='Inicia sesión (público, con límite de intentos por IP).',
        request=IniciarSesionSerializer,
        responses={200: AdministradorSerializer},
    )
    def post(self, request):
        datos = _validar(IniciarSesionSerializer, request)
        resultado = services.iniciar_sesion(datos["correo"], datos["contrasena"], ip_cliente(request))
        respuesta = {
            "token_acceso": resultado["token_acceso"],
            "token_renovacion": resultado["token_renovacion"],
            "tipo_token": "Bearer",
            "expira_en_segundos": SEGUNDOS_ACCESO,
            "usuario": AdministradorSerializer(resultado["usuario"]).data,
        }
        return Response(respuesta, status=status.HTTP_200_OK)

    @extend_schema(
        summary='Datos y rol de la cuenta con sesión activa (requiere token).',
        responses={200: AdministradorSerializer},
    )
    def get(self, request):
        return Response(AdministradorSerializer(request.user).data, status=status.HTTP_200_OK)

    @extend_schema(summary='Cierra la sesión (requiere token).', responses={204: None})
    def delete(self, request):
        services.cerrar_sesion(request.user)
        return Response(status=status.HTTP_204_NO_CONTENT)


class RenovacionSesionView(APIView):
    """POST /api/v1/auth/sesion/renovacion   Entrega un nuevo token de acceso (público)."""

    authentication_classes = []
    permission_classes = [AllowAny]

    @extend_schema(
        summary='Entrega un nuevo token de acceso (público).',
        request=RenovarSesionSerializer,
        responses={200: OpenApiTypes.OBJECT},
    )
    def post(self, request):
        datos = _validar(RenovarSesionSerializer, request)
        token_acceso = services.renovar_sesion(datos["token_renovacion"])
        respuesta = {
            "token_acceso": token_acceso,
            "tipo_token": "Bearer",
            "expira_en_segundos": SEGUNDOS_ACCESO,
        }
        return Response(respuesta, status=status.HTTP_200_OK)


# Recuperación de contraseña
class RecuperacionContrasenaView(APIView):
    """POST /api/v1/auth/contrasena/recuperacion   Envía el código de 6 dígitos al correo (público, con límite por IP)."""

    authentication_classes = []
    permission_classes = [AllowAny]
    # Evita el envío masivo de correos desde una misma IP
    throttle_classes = [LimitePorIp]
    throttle_scope = "recuperacion"

    @extend_schema(
        summary='Envía el código de 6 dígitos al correo (público, con límite por IP).',
        request=SolicitarRecuperacionSerializer,
        responses={202: OpenApiTypes.OBJECT},
    )
    def post(self, request):
        datos = _validar(SolicitarRecuperacionSerializer, request)
        tiempos = services.solicitar_recuperacion(datos["correo"])
        return Response({"mensaje": MENSAJE_RECUPERACION, **tiempos}, status=status.HTTP_202_ACCEPTED)


class VerificacionCodigoView(APIView):
    """POST /api/v1/auth/contrasena/verificacion   Valida el código y entrega la autorización para cambiar la contraseña (público, con límite por IP)."""

    authentication_classes = []
    permission_classes = [AllowAny]
    # Frena la prueba masiva de códigos desde una misma IP (cada código además admite pocos intentos)
    throttle_classes = [LimitePorIp]
    throttle_scope = "verificacion"

    @extend_schema(
        summary='Valida el código y entrega la autorización para cambiar la contraseña (público, límite por IP).',
        request=VerificarCodigoSerializer,
        responses={200: OpenApiTypes.OBJECT},
    )
    def post(self, request):
        datos = _validar(VerificarCodigoSerializer, request)
        autorizacion = services.verificar_codigo(datos["correo"], datos["codigo"])
        return Response(autorizacion, status=status.HTTP_200_OK)


class RestablecimientoContrasenaView(APIView):
    """POST /api/v1/auth/contrasena/restablecimiento   Define la nueva contraseña con la autorización del paso anterior (público)."""

    authentication_classes = []
    permission_classes = [AllowAny]

    @extend_schema(
        summary='Define la nueva contraseña con la autorización del paso anterior (público).',
        request=RestablecerContrasenaSerializer,
        responses={204: None},
    )
    def post(self, request):
        datos = _validar(RestablecerContrasenaSerializer, request)
        services.restablecer_contrasena(datos["token_restablecimiento"], datos["nueva_contrasena"])
        return Response(status=status.HTTP_204_NO_CONTENT)