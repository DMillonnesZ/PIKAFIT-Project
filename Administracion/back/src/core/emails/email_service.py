"""Servicio único de envío de correos: HTML con herencia de plantillas, versión en texto plano e imágenes incrustadas."""
import contextvars
import logging
import threading
from email.mime.image import MIMEImage
from pathlib import Path

from django.conf import settings
from django.core.mail import EmailMultiAlternatives
from django.template.loader import render_to_string

logger = logging.getLogger(__name__)

CONSOLA = "django.core.mail.backends.console.EmailBackend"

CARPETA_IMAGENES = Path(__file__).resolve().parent.parent / "static" / "emails"

# Imágenes de la plantilla padre: Content-ID usado en el HTML (src="cid:logo") y archivo en static/emails
IMAGENES_BASE = {
    "logo": "logo.png",
    "ilustracion": "ilustracion_seguridad.png",
}


def enviar_correo(destinatario, asunto, plantilla, contexto):
    """
    Envía emails/<plantilla>.html con su versión emails/<plantilla>.txt.

    Devuelve True si se envió y False si el envío está desactivado o falló.
    No lanza excepciones: quien llama decide si un fallo debe cortar el flujo.
    """
    if not settings.EMAIL_ENABLED:
        logger.info("Envío de correos desactivado (EMAIL_ENABLED=False); plantilla %s no enviada", plantilla)
        return False

    if settings.EMAIL_BACKEND == CONSOLA:
        # EMAIL_MODO=consola (solo desarrollo): como la app del socio, una línea con el código en el log de admin-back
        # en vez del correo entero (que trae las imágenes en base64 y esconde el código)
        logger.warning("[correo consola] %s para %s: código %s", plantilla, destinatario, contexto.get("codigo", "—"))
        return True

    contexto = {**contexto, "asunto": asunto}
    html = render_to_string(f"emails/{plantilla}.html", contexto)
    texto = render_to_string(f"emails/{plantilla}.txt", contexto)

    correo = EmailMultiAlternatives(asunto, texto, settings.DEFAULT_FROM_EMAIL, [destinatario])
    correo.attach_alternative(html, "text/html")
    correo.mixed_subtype = "related"  # las imágenes viajan dentro del correo y el HTML las usa con cid:
    for content_id, archivo in IMAGENES_BASE.items():
        _adjuntar_imagen(correo, content_id, archivo)

    try:
        correo.send()
    except Exception:  # el log no guarda el destinatario ni el contenido
        logger.exception("No se pudo enviar el correo (plantilla %s)", plantilla)
        return False
    return True


def enviar_correo_en_segundo_plano(destinatario, asunto, plantilla, contexto):
    """
    Envía el correo en un hilo aparte y vuelve de inmediato: la petición HTTP no espera al servidor SMTP.

    Así la respuesta es rápida y tarda lo mismo exista o no la cuenta (no revela qué correos están registrados).
    Los fallos quedan en el log, como en enviar_correo. Con EMAIL_SEGUNDO_PLANO=False (pruebas) envía en el momento.
    """
    if not settings.EMAIL_SEGUNDO_PLANO:
        enviar_correo(destinatario, asunto, plantilla, contexto)
        return
    # Un hilo nuevo no hereda el contexto: se copia para que su log lleve el id de la petición
    contexto_peticion = contextvars.copy_context()
    hilo = threading.Thread(
        target=contexto_peticion.run,
        args=(enviar_correo, destinatario, asunto, plantilla, contexto),
        name=f"correo-{plantilla}",
        daemon=True,
    )
    hilo.start()


# Utilidades internas
def _adjuntar_imagen(correo, content_id, archivo):
    ruta = CARPETA_IMAGENES / archivo
    if not ruta.is_file():
        logger.warning("Falta la imagen %s del correo; se envía sin ella", archivo)
        return
    imagen = MIMEImage(ruta.read_bytes(), _subtype="png")
    imagen.add_header("Content-ID", f"<{content_id}>")
    imagen.add_header("Content-Disposition", "inline", filename=archivo)
    correo.attach(imagen)