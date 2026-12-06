"""Errores del registro de asistencia: el lector muestra el mensaje tal cual."""
from core.excepciones import NegocioException


class PaseInvalido(NegocioException):
    estado = 400
    codigo = "PASE_INVALIDO"
    mensaje = "Este código no es un pase de PikaFit. Pide al socio que abra \"Mi pase\" y vuelva a mostrarlo."


class PaseVencido(NegocioException):
    estado = 409
    codigo = "PASE_VENCIDO"
    mensaje = "El pase venció o ya se usó. Pide al socio que lo vuelva a mostrar."


class AccesoNoPermitido(NegocioException):
    """El pase es válido pero el socio no puede entrar: plan vencido o por iniciar, o cuenta desactivada."""

    estado = 409
    codigo = "ACCESO_NO_PERMITIDO"
