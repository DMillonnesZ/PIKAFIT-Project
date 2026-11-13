package com.pikafit.usuario.correo.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Mismas variables de entorno que el panel: EMAIL_ENABLED, EMAIL_MODO (consola o smtp) y DEFAULT_FROM_EMAIL.
 * Los datos del servidor SMTP van en spring.mail.*.
 */
@ConfigurationProperties("app.correo")
public record PropiedadesCorreo(boolean habilitado, String modo, String remitente) {

    boolean porSmtp() {
        return "smtp".equalsIgnoreCase(modo);
    }
}
