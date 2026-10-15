"""Reglas de negocio de autenticación del personal. No conoce HTTP: recibe datos validados y lanza excepciones de dominio."""
from django.contrib.auth.hashers import make_password
from django.contrib.auth.password_validation import validate_password
from django.contrib.auth.tokens import default_token_generator
from django.core.exceptions import ValidationError as DjangoValidationError
from django.utils import timezone
from rest_framework.exceptions import ValidationError
from rest_framework_simplejwt.exceptions import TokenError

from core.identificadores import extraer_codigo

from .correos import enviar_enlace_recuperacion
from .excepciones import CredencialesInvalidas, CuentaInactiva, EnlaceInvalido, SesionInvalida
from .models import Administrador
from .tokens import TokenPikaFit, emitir_tokens


# Utilidades internas
def _normalizar(correo):
    return correo.strip().lower()


def _buscar_por_codigo(texto):
    """Acepta el identificador completo (slug-codigo) o solo el código; formato inválido equivale a no encontrado."""
    codigo = extraer_codigo(texto)
    if codigo is None:
        return None
    return Administrador.objects.filter(codigo=codigo).first()


# Sesión
def iniciar_sesion(correo, contrasena):
    administrador = Administrador.objects.filter(correo=_normalizar(correo)).first()
    if administrador is None:
        make_password(contrasena)  # mismo tiempo de respuesta exista o no el correo
        raise CredencialesInvalidas()
    if not administrador.check_password(contrasena):
        raise CredencialesInvalidas()
    if not administrador.activo:  # solo se informa si la contraseña es correcta
        raise CuentaInactiva()
    administrador.last_login = timezone.now()
    administrador.save(update_fields=["last_login"])
    return {**emitir_tokens(administrador), "usuario": administrador}


def renovar_sesion(token_renovacion):
    try:
        refresh = TokenPikaFit(token_renovacion)  # valida firma, vencimiento y tipo "refresh"
    except TokenError:
        raise SesionInvalida()
    administrador = _buscar_por_codigo(refresh.get("user_id"))
    if administrador is None or not administrador.activo or refresh.get("ver") != administrador.version_sesion:
        raise SesionInvalida()
    return emitir_tokens(administrador)["token_acceso"]  # con el rol actualizado


def cerrar_sesion(administrador):
    administrador.version_sesion += 1
    administrador.save(update_fields=["version_sesion"])


# Recuperación de contraseña
def solicitar_recuperacion(correo):
    administrador = Administrador.objects.filter(correo=_normalizar(correo), activo=True).first()
    if administrador is None:
        return  # no se revela si el correo existe
    uid = administrador.codigo  # código público: ya es seguro para una URL, no necesita base64
    token = default_token_generator.make_token(administrador)
    enviar_enlace_recuperacion(administrador, uid, token)


def restablecer_contrasena(uid, token, nueva_contrasena):
    administrador = _buscar_por_codigo(uid)
    # check_token falla si venció (PASSWORD_RESET_TIMEOUT) o si la contraseña ya cambió (un solo uso)
    if administrador is None or not administrador.activo or not default_token_generator.check_token(administrador, token):
        raise EnlaceInvalido()
    try:
        validate_password(nueva_contrasena, user=administrador)
    except DjangoValidationError as error:
        raise ValidationError({"nueva_contrasena": error.messages})
    administrador.set_password(nueva_contrasena)
    administrador.version_sesion += 1  # cierra las sesiones abiertas con la contraseña anterior
    administrador.save(update_fields=["password", "version_sesion"])