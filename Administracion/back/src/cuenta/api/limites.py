"""Límite de solicitudes por IP de los endpoints públicos de la cuenta (rate limiting de DRF por zona)."""
from rest_framework.throttling import ScopedRateThrottle

from bitacora.aplicacion.seguridad import registrar_evento
from bitacora.persistencia.models import TipoEventoSeguridad


class LimitePorIp(ScopedRateThrottle):
    """
    ScopedRateThrottle (zona = throttle_scope de la vista; tasas en settings.REST_FRAMEWORK) que además deja en
    eventos_seguridad la primera vez que una IP pasa el límite en cada ventana, no un evento por petición rechazada.
    """

    def allow_request(self, request, view):
        self.ip = self.get_ident(request)  # la misma IP con la que DRF cuenta las solicitudes
        return super().allow_request(request, view)

    def throttle_failure(self):
        espera = int(self.wait() or 0) + 1
        if self.cache.add(f"evento_limite_{self.key}", True, timeout=espera):
            registrar_evento(TipoEventoSeguridad.LIMITE_SOLICITUDES, self.ip, zona=self.scope)
        return super().throttle_failure()
