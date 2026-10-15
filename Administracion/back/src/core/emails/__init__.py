"""Envío de correos del sistema con plantillas Django (padre e hijas) e imágenes incrustadas."""
from .email_service import enviar_correo

__all__ = ["enviar_correo"]