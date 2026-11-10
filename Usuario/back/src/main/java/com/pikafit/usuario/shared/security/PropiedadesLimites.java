package com.pikafit.usuario.shared.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Límite de solicitudes por IP en las rutas públicas de la cuenta. Mismo formato y mismas variables que el panel:
 * "cantidad/periodo" con periodo sec, min, hour o day (LIMITE_INICIO_SESION=10/min, LIMITE_RECUPERACION=5/hour,
 * LIMITE_VERIFICACION=10/min).
 */
@ConfigurationProperties("app.limites")
public record PropiedadesLimites(
        String inicioSesion,
        String verificacion,
        String recuperacion,
        String renovacion) {
}
