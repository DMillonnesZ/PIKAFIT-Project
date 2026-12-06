package com.pikafit.usuario.ia.infrastructure.gemini;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Gemini (application.yml, sección app.ia).
 *
 * @param llave  llave de la API de Gemini (GEMINI_API_KEY, de Google AI Studio). Vacía: sin funciones con IA
 * @param modelo modelo de Gemini (GEMINI_MODELO)
 */
@ConfigurationProperties("app.ia")
public record PropiedadesIa(String llave, String modelo) {

    static final String MODELO_POR_DEFECTO = "gemini-3.5-flash-lite";

    public PropiedadesIa {
        llave = llave == null || llave.isBlank() ? null : llave.strip();
        modelo = modelo == null || modelo.isBlank() ? MODELO_POR_DEFECTO : modelo.strip();
    }
}
