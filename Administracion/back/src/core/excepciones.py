"""
Excepciones base y manejador global de errores.

Todas las respuestas de error de la API salen con el mismo formato:
{timestamp, status, error, message, path, codigo, errors}
"""
import logging
from http import HTTPStatus

from django.core.exceptions import PermissionDenied as DjangoPermissionDenied
from django.http import Http404, JsonResponse
from django.utils import timezone
from rest_framework import exceptions
from rest_framework.response import Response

from .campos import FORMATO_FECHA_HORA_UTC
from .red import ip_cliente

logger = logging.getLogger(__name__)
seguridad = logging.getLogger("cuenta.seguridad")

MENSAJE_ERROR_INTERNO = "Ocurrió un error inesperado. Inténtalo nuevamente más tarde."
MENSAJE_NO_ENCONTRADO = "El recurso solicitado no existe."
MENSAJE_SESION_INVALIDA = "Tu sesión no es válida o ha expirado. Inicia sesión nuevamente."
MENSAJE_CUENTA_INACTIVA = "Tu cuenta está desactivada. Comunícate con tu jefe o con la gerencia del gimnasio."


# Excepciones base de dominio
class NegocioException(Exception):
    """Base de las excepciones de dominio. Cada módulo define las suyas heredando de esta."""

    estado = 400
    codigo = "REGLA_DE_NEGOCIO"
    mensaje = "La operación no cumple una regla de negocio."

    def __init__(self, mensaje=None, errores=None, cabeceras=None):
        self.mensaje = mensaje or self.mensaje
        self.errores = errores or {}
        self.cabeceras = cabeceras or {}  # cabeceras HTTP extra de la respuesta (ej. Retry-After)
        super().__init__(self.mensaje)


class RecursoNoEncontrado(NegocioException):
    """La ruta existe pero el registro buscado no (por ejemplo, un identificador que no está en la base)."""

    estado = 404
    codigo = "NO_ENCONTRADO"
    mensaje = MENSAJE_NO_ENCONTRADO


class ConflictoException(NegocioException):
    estado = 409
    codigo = "CONFLICTO"
    mensaje = "La operación entra en conflicto con el estado actual del recurso."


class DatoDuplicado(ConflictoException):
    """Un dato que debe ser único (correo, DNI, nombre de sede…) ya está registrado: el mensaje va bajo ese campo."""

    codigo = "DATO_DUPLICADO"
    mensaje = "Ya existe un registro con ese dato. Revisa los campos indicados."

    def __init__(self, campo, mensaje_campo):
        super().__init__(errores={campo: [mensaje_campo]})


class OperacionNoPermitida(NegocioException):
    """La acción es válida en general pero no sobre este registro (la propia cuenta, la sede principal…)."""

    estado = 409
    codigo = "OPERACION_NO_PERMITIDA"


class SinPermiso(NegocioException):
    """Con sesión y con el rol, pero el registro es de otra sede o clínica (HU-006)."""

    estado = 403
    codigo = "SIN_PERMISO"
    mensaje = "No tienes permisos para realizar esta acción."


class ArchivoMuyGrande(NegocioException):
    estado = 413
    codigo = "ARCHIVO_MUY_GRANDE"
    mensaje = "El archivo es demasiado grande."


class ServicioNoDisponible(NegocioException):
    """Un servicio externo (correo, LLM, push) no respondió. Nunca se devuelven datos parciales."""

    estado = 503
    codigo = "SERVICIO_NO_DISPONIBLE"
    mensaje = "Un servicio externo no está disponible en este momento. Inténtalo nuevamente más tarde."


# Utilidades internas
def _cuerpo(estado, codigo, mensaje, request, errores=None):
    return {
        "timestamp": timezone.now().strftime(FORMATO_FECHA_HORA_UTC),
        "status": estado,
        "error": HTTPStatus(estado).phrase,
        "message": mensaje,
        "path": request.path if request is not None else "",
        "codigo": codigo,
        "errors": errores or {},
    }


def _agrupar(detalle, campo="general", salida=None):
    """Convierte los errores de validación de DRF en {campo: [mensajes]}."""
    salida = {} if salida is None else salida
    if isinstance(detalle, dict):
        for clave, valor in detalle.items():
            nombre = "general" if clave in ("non_field_errors", "detail") else clave
            _agrupar(valor, nombre, salida)
    elif isinstance(detalle, list):
        for item in detalle:
            _agrupar(item, campo, salida)
    else:
        salida.setdefault(campo, []).append(str(detalle))
    return salida


def _codigo_y_mensaje(exc):
    """Traduce las excepciones propias de DRF y simplejwt a un código y un mensaje en español."""
    if isinstance(exc, exceptions.ValidationError):
        return "DATOS_INVALIDOS", "Algunos datos no son válidos. Revisa los campos indicados."
    if isinstance(exc, exceptions.NotAuthenticated):
        return "NO_AUTENTICADO", "Debes iniciar sesión para acceder a este recurso."
    if isinstance(exc, exceptions.AuthenticationFailed):
        if exc.get_codes() == "user_inactive":  # token válido de una cuenta desactivada después
            return "CUENTA_INACTIVA", MENSAJE_CUENTA_INACTIVA
        return "SESION_INVALIDA", MENSAJE_SESION_INVALIDA
    if isinstance(exc, exceptions.PermissionDenied):
        return "SIN_PERMISO", "No tienes permisos para realizar esta acción."
    if isinstance(exc, exceptions.NotFound):
        return "NO_ENCONTRADO", MENSAJE_NO_ENCONTRADO
    if isinstance(exc, exceptions.MethodNotAllowed):
        return "METODO_NO_PERMITIDO", "El método HTTP utilizado no está permitido en este recurso."
    if isinstance(exc, exceptions.Throttled):
        return "DEMASIADAS_SOLICITUDES", "Has realizado demasiadas solicitudes. Inténtalo nuevamente en unos minutos."
    if isinstance(exc, (exceptions.ParseError, exceptions.UnsupportedMediaType)):
        return "PETICION_INVALIDA", "El cuerpo de la petición debe ser un JSON válido."
    return "ERROR", str(exc.detail)  # cualquier otra excepción de DRF conserva su texto


# Manejador global (registrado en settings.REST_FRAMEWORK["EXCEPTION_HANDLER"])
def manejador_global(exc, context):
    """Convierte cualquier excepción de la API en una respuesta con el formato uniforme."""
    request = context.get("request")

    if isinstance(exc, NegocioException):
        return Response(_cuerpo(exc.estado, exc.codigo, exc.mensaje, request, exc.errores),
                        status=exc.estado, headers=exc.cabeceras)

    if isinstance(exc, Http404):
        exc = exceptions.NotFound()
    elif isinstance(exc, DjangoPermissionDenied):
        exc = exceptions.PermissionDenied()

    if isinstance(exc, exceptions.APIException):
        codigo, mensaje = _codigo_y_mensaje(exc)
        errores = _agrupar(exc.detail) if isinstance(exc, exceptions.ValidationError) else {}
        cabeceras = {}
        auth_header = getattr(exc, "auth_header", None)
        if auth_header:
            cabeceras["WWW-Authenticate"] = auth_header
        espera = getattr(exc, "wait", None)
        if espera:
            cabeceras["Retry-After"] = str(int(espera))
        if isinstance(exc, exceptions.Throttled) and request is not None:
            seguridad.warning("Límite de solicitudes superado en %s %s (IP %s)", request.method, request.path,
                              ip_cliente(request))
        return Response(_cuerpo(exc.status_code, codigo, mensaje, request, errores),
                        status=exc.status_code, headers=cabeceras)

    logger.exception("Error no controlado en %s", request.path if request else "?", exc_info=exc)
    return Response(_cuerpo(500, "ERROR_INTERNO", MENSAJE_ERROR_INTERNO, request), status=500)

    
# Rutas fuera de DRF (registradas en config/urls.py como handler404 y handler500)
def ruta_no_encontrada(request, exception=None):
    """La URL no coincide con ninguna ruta: responde JSON en vez de la página HTML de Django."""
    cuerpo = _cuerpo(404, "NO_ENCONTRADO", MENSAJE_NO_ENCONTRADO, request)
    return JsonResponse(cuerpo, status=404, json_dumps_params={"ensure_ascii": False})


def error_interno(request):
    """Error no controlado fuera de DRF: responde JSON sin exponer detalles internos."""
    cuerpo = _cuerpo(500, "ERROR_INTERNO", MENSAJE_ERROR_INTERNO, request)
    return JsonResponse(cuerpo, status=500, json_dumps_params={"ensure_ascii": False})