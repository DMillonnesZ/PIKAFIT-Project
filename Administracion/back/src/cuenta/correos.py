"""Correos del módulo cuenta. El envío y las plantillas los resuelve core.emails."""
from django.utils import timezone

from core.emails import enviar_correo

ASUNTO_CODIGO = "PikaFit: tu código para restablecer la contraseña"


def enviar_codigo_recuperacion(administrador, codigo, fecha_expiracion, minutos):
    """Envía el código de 6 dígitos. Si el envío falla queda registrado en el log y el flujo continúa."""
    contexto = {
        "nombre": administrador.nombre_completo,
        "codigo": codigo,
        "minutos": minutos,
        "hora_limite": timezone.localtime(fecha_expiracion).strftime("%H:%M"),
    }
    return enviar_correo(administrador.correo, ASUNTO_CODIGO, "codigo_verificacion", contexto)