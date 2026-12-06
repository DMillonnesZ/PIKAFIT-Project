"""Errores de dominio del módulo cuenta. El formato de respuesta lo arma core.excepciones."""
from core.excepciones import MENSAJE_CUENTA_INACTIVA, MENSAJE_SESION_INVALIDA, NegocioException


class CredencialesInvalidas(NegocioException):
    estado = 401
    codigo = "CREDENCIALES_INVALIDAS"
    mensaje = "El correo o la contraseña son incorrectos."  # genérico: no revela cuál de los dos falló


class CuentaInactiva(NegocioException):
    estado = 403
    codigo = "CUENTA_INACTIVA"
    mensaje = MENSAJE_CUENTA_INACTIVA


class ClinicaInactiva(CuentaInactiva):
    """La cuenta está activa, pero su clínica dejó de estar afiliada (la gerencia la desactivó)."""

    codigo = "CLINICA_INACTIVA"
    mensaje = "Tu clínica no está activa en PikaFit. Comunícate con la gerencia del gimnasio."


class SesionInvalida(NegocioException):
    estado = 401
    codigo = "SESION_INVALIDA"
    mensaje = MENSAJE_SESION_INVALIDA


class CodigoInvalido(NegocioException):
    estado = 400
    codigo = "CODIGO_INVALIDO_O_VENCIDO"
    # genérico: no revela si el correo existe, si el código venció o si se agotaron los intentos
    mensaje = "El código no es válido o ya venció. Revisa tu correo o solicita un código nuevo."


class RestablecimientoInvalido(NegocioException):
    estado = 400
    codigo = "RESTABLECIMIENTO_INVALIDO_O_VENCIDO"
    mensaje = "La autorización para cambiar la contraseña no es válida, ya fue usada o venció. Solicita un código nuevo."


class CuentaBloqueada(NegocioException):
    """Demasiados intentos fallidos con el mismo correo: se rechaza un tiempo aunque la contraseña sea correcta."""

    estado = 429
    codigo = "INTENTOS_AGOTADOS"
    # genérico: sale igual exista o no la cuenta
    mensaje = "Hiciste demasiados intentos fallidos. Por seguridad, espera unos minutos o restablece tu contraseña."

    def __init__(self, segundos_restantes):
        super().__init__(cabeceras={"Retry-After": str(segundos_restantes)})
