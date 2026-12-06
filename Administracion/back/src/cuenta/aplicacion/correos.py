"""Correos del módulo cuenta. El envío y las plantillas los resuelve core.emails."""
from django.utils import timezone

from core.emails import enviar_correo_en_segundo_plano
from cuenta.aplicacion.alcance import cargo_de

ASUNTO_CODIGO = "PikaFit: tu código para restablecer la contraseña"
ASUNTO_ACTIVACION = "PikaFit: activa tu cuenta del panel de administración"


def enviar_codigo_recuperacion(administrador, codigo, fecha_expiracion, minutos):
    """
    Envía el código de 6 dígitos en segundo plano: la respuesta al usuario no espera al servidor de correo.
    Si el envío falla queda registrado en el log y el flujo continúa.
    """
    contexto = {
        "nombre": administrador.nombre_completo,
        "codigo": codigo,
        "minutos": minutos,
        "hora_limite": timezone.localtime(fecha_expiracion).strftime("%H:%M"),
    }
    enviar_correo_en_segundo_plano(administrador.correo, ASUNTO_CODIGO, "codigo_verificacion", contexto)

def enviar_codigo_activacion(administrador, codigo, fecha_expiracion, horas):
    """Bienvenida con el código para activar la cuenta y crear la contraseña (en segundo plano, como el anterior)."""
    limite = timezone.localtime(fecha_expiracion)
    contexto = {
        "nombre": administrador.nombre_completo,
        "rol": cargo_de(administrador).label,
        "codigo": codigo,
        "horas": horas,
        "fecha_limite": limite.strftime("%d/%m/%Y"),
        "hora_limite": limite.strftime("%H:%M"),
    }
    enviar_correo_en_segundo_plano(administrador.correo, ASUNTO_ACTIVACION, "codigo_activacion", contexto)
