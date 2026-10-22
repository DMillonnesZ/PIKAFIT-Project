"""Envío de correos del sistema con plantillas Django (padre e hijas) e imágenes incrustadas."""
from .email_service import enviar_correo, enviar_correo_en_segundo_plano

__all__ = ["enviar_correo", "enviar_correo_en_segundo_plano"]