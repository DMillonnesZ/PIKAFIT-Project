"""
Identificador de solicitud (como el "ID de solicitud" de Google o Microsoft).

Cada petición recibe un id aleatorio que:
- viaja en la cabecera X-Request-ID de la respuesta (el front lo muestra en la pantalla de error 500/503),
- aparece en cada línea del log de esa petición: con el id que reporta el usuario se encuentra el error exacto.
No revela nada interno: es solo un número al azar.
"""
import contextvars
import logging
import secrets

ENCABEZADO = "X-Request-ID"
SIN_SOLICITUD = "-"

# ContextVar: cada petición (y los hilos que copian su contexto) ve su propio id
_id_actual = contextvars.ContextVar("id_solicitud", default=SIN_SOLICITUD)


def generar_id():
    """12 caracteres hexadecimales al azar (ej. a3f9c2e1b7d4)."""
    return secrets.token_hex(6)


def id_actual():
    """Id de la petición en curso, o "-" fuera de una petición (comandos, arranque)."""
    return _id_actual.get()


class IdSolicitudMiddleware:
    """
    Asigna un id a cada petición, lo deja disponible para el log y lo devuelve en X-Request-ID.
    Siempre lo genera el servidor: un id enviado por el cliente se ignora para que nadie
    pueda falsear ni ensuciar los logs.
    """

    def __init__(self, get_response):
        self.get_response = get_response

    def __call__(self, request):
        id_solicitud = generar_id()
        request.id_solicitud = id_solicitud
        marca = _id_actual.set(id_solicitud)
        try:
            respuesta = self.get_response(request)
        finally:
            _id_actual.reset(marca)
        respuesta[ENCABEZADO] = id_solicitud
        return respuesta


class FiltroIdSolicitud(logging.Filter):
    """Agrega el id de la petición en curso a cada línea del log ({id_solicitud} en el formato)."""

    def filter(self, record):
        record.id_solicitud = _id_actual.get()
        return True
