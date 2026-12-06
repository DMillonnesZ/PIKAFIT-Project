"""IP del cliente que hizo la petición."""

from rest_framework.throttling import BaseThrottle

IP_DESCONOCIDA = "desconocida"


def ip_cliente(request) -> str:
    """
    La misma IP que usa el límite de solicitudes de DRF: con PROXIES_CONFIABLES=0 sale de la conexión (nadie la
    falsea con X-Forwarded-For); detrás de Nginx (PROXIES_CONFIABLES=1) es la IP real que anota el proxy.
    """
    return BaseThrottle().get_ident(request) or IP_DESCONOCIDA
