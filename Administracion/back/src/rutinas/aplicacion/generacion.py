"""
Video corto de un ejercicio generado con IA (fal.ai, modelo LTX Video: unos US$ 0.02 por video).

Si la máquina tiene foto, el video parte de ella (modo imagen a video): sale la máquina real de la sede. Si no, se
genera solo con la instrucción (texto a video). La foto se sube primero al almacenamiento de fal.ai, porque el
servicio no puede leer archivos del panel (en local ni siquiera tiene dirección pública).

Funciona con FAL_KEY en el .env; sin ella el panel no ofrece el botón. El pedido va a la cola de fal.ai y se
consulta después (tarda de segundos a un par de minutos): así ninguna petición del panel queda esperando.
Solo se envía la descripción del ejercicio (nombre, máquina, categoría, músculos); ningún dato de personas reales.
"""
import json
import logging
import urllib.error
import urllib.request

import fal_client
from django.conf import settings

from core.excepciones import OperacionNoPermitida, ServicioNoDisponible
from rutinas.dominio.constantes import MAXIMO_MEDIO_MB

registro = logging.getLogger("rutinas")

MODELO = "fal-ai/ltx-video"
COLA = f"https://queue.fal.run/{MODELO}"  # el estado y el resultado de los dos modos se consultan aquí
DESDE_IMAGEN = f"{COLA}/image-to-video"
ESPERA_SEGUNDOS = 20
MAXIMO_VIDEO_BYTES = MAXIMO_MEDIO_MB * 1024 * 1024
MENSAJE_NO_DISPONIBLE = "No se pudo conectar con el generador de videos. Inténtalo en unos minutos."
MENSAJE_CLAVE = "La clave del generador de videos no es válida. Revisa la clave configurada en el servidor."
MENSAJE_SALDO = "La cuenta del generador de videos no tiene saldo. Recarga créditos para seguir generando."
MENSAJE_PERMISO = "La clave del generador de videos no tiene permiso para este modelo de video."


class Pendiente(Exception):
    """El video todavía se está generando."""


class Fallida(Exception):
    """El servicio no pudo generar el video."""


def disponible() -> bool:
    return bool(settings.FAL_KEY)


def _detalle(error: urllib.error.HTTPError) -> str:
    """Texto de la respuesta de error de fal.ai (para el registro y para distinguir la falta de saldo)."""
    try:
        return error.read(2000).decode("utf-8", "replace")
    except OSError:  # la respuesta pudo cerrarse
        return ""


def _pedir(url: str, cuerpo: dict | None = None) -> dict:
    datos = json.dumps(cuerpo).encode() if cuerpo is not None else None
    solicitud = urllib.request.Request(url, data=datos, method="POST" if cuerpo is not None else "GET", headers={
        "Authorization": f"Key {settings.FAL_KEY}", "Content-Type": "application/json", "Accept": "application/json",
    })
    try:
        with urllib.request.urlopen(solicitud, timeout=ESPERA_SEGUNDOS) as respuesta:
            return json.loads(respuesta.read())
    except urllib.error.HTTPError as error:
        detalle = _detalle(error)
        registro.warning("fal.ai respondió %s en %s: %s", error.code, url, detalle)
        if error.code in (400, 422):
            raise Fallida() from error
        if error.code == 401:
            raise OperacionNoPermitida(MENSAJE_CLAVE) from error
        if error.code == 403:
            sin_saldo = any(palabra in detalle.lower() for palabra in ("balance", "locked", "billing"))
            raise OperacionNoPermitida(MENSAJE_SALDO if sin_saldo else MENSAJE_PERMISO) from error
        raise ServicioNoDisponible(MENSAJE_NO_DISPONIBLE) from error
    except (urllib.error.URLError, TimeoutError, ValueError) as error:
        registro.warning("No se pudo consultar fal.ai (%s): %s", url, error)
        raise ServicioNoDisponible(MENSAJE_NO_DISPONIBLE) from error


def _subir_imagen(contenido: bytes, tipo: str) -> str:
    """URL pública de la foto en el almacenamiento de fal.ai."""
    try:
        return fal_client.SyncClient(key=settings.FAL_KEY, default_timeout=ESPERA_SEGUNDOS).upload(
            contenido, tipo, "maquina.webp")
    except Exception as error:  # la librería lanza errores propios de red y de HTTP
        registro.warning("No se pudo subir la foto de la máquina a fal.ai: %s", error)
        raise ServicioNoDisponible(MENSAJE_NO_DISPONIBLE) from error


def iniciar(prompt: str, negativo: str, imagen: tuple[bytes, str] | None = None) -> str:
    """
    Encola el video (la instrucción la arma dominio/prompt_video.py); devuelve el id del pedido.
    imagen: (bytes, tipo) de la foto de la máquina para usarla como primer cuadro.
    """
    if not disponible():
        raise ServicioNoDisponible("La generación con IA no está configurada.")
    cuerpo = {"prompt": prompt, "negative_prompt": negativo}
    if imagen is not None:
        cuerpo["image_url"] = _subir_imagen(*imagen)
    respuesta = _pedir(DESDE_IMAGEN if imagen is not None else COLA, cuerpo)
    pedido = respuesta.get("request_id")
    if not isinstance(pedido, str) or not pedido:
        raise ServicioNoDisponible(MENSAJE_NO_DISPONIBLE)
    return pedido


def resultado(pedido: str) -> bytes:
    """El video listo (bytes del MP4). Lanza Pendiente mientras se genera y Fallida si el servicio no pudo."""
    estado = _pedir(f"{COLA}/requests/{pedido}/status").get("status")
    if estado in ("IN_QUEUE", "IN_PROGRESS"):
        raise Pendiente()
    if estado != "COMPLETED":
        raise Fallida()
    video = (_pedir(f"{COLA}/requests/{pedido}").get("video") or {}).get("url")
    if not isinstance(video, str) or not video.startswith("https://"):
        raise Fallida()
    try:
        with urllib.request.urlopen(video, timeout=ESPERA_SEGUNDOS) as respuesta:
            contenido = respuesta.read(MAXIMO_VIDEO_BYTES + 1)
    except (urllib.error.URLError, TimeoutError) as error:
        registro.warning("No se pudo descargar el video generado: %s", error)
        raise ServicioNoDisponible(MENSAJE_NO_DISPONIBLE) from error
    if len(contenido) > MAXIMO_VIDEO_BYTES:
        raise Fallida()
    return contenido
