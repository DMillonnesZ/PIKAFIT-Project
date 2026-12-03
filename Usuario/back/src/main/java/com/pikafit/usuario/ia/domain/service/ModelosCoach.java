package com.pikafit.usuario.ia.domain.service;

import java.util.Map;

/**
 * Los modelos gratuitos de Gemini que el socio puede elegir para el Coach IA. "rapido" (o ninguno) usa el modelo
 * configurado (GEMINI_MODELO).
 */
public final class ModelosCoach {

    public static final String RAPIDO = "rapido";
    private static final Map<String, String> MODELOS = Map.of(
            "equilibrado", "gemini-3.6-flash",
            "profundo", "gemini-3.8-flash");

    private ModelosCoach() {
    }

    /** El modelo de Gemini para esa opción; null: el configurado. */
    public static String gemini(String opcion) {
        return opcion == null ? null : MODELOS.get(opcion);
    }
}
