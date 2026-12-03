package com.pikafit.usuario.shared.security;

import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

/**
 * Regla de las rutas del espacio del socio (rutina, coach, pase QR y perfil): sesión válida y chequeo general
 * completo. Sin sesión responde como cualquier ruta privada; con el chequeo pendiente, 403 CHEQUEO_PENDIENTE.
 */
final class AccesoAlEspacio {

    private AccesoAlEspacio() {
    }

    static AuthorizationManager<RequestAuthorizationContext> conChequeoCompleto(ChequeoDelSocio chequeo) {
        return (autenticacion, contexto) -> {
            if (!(autenticacion.get() instanceof SesionAutenticada sesion)) {
                return new AuthorizationDecision(false);
            }
            if (!chequeo.completo(((SocioAutenticado) sesion.getPrincipal()).cuentaId())) {
                throw new ChequeoPendienteDenegado();
            }
            return new AuthorizationDecision(true);
        };
    }
}
