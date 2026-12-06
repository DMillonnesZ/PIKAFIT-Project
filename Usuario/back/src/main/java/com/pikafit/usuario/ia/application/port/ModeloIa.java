package com.pikafit.usuario.ia.application.port;

import java.util.List;

/** Puerto: el modelo de lenguaje que responde (Gemini). */
public interface ModeloIa {

    /** false sin la llave (GEMINI_API_KEY): las funciones con IA avisan que no están disponibles. */
    boolean habilitado();

    /**
     * Respuesta en texto del modelo. Los documentos (PDF, imágenes o audio) van junto al último turno. temperatura: 0
     * (preciso) a 1 (creativo). Lanza ServicioNoDisponibleException si no respondió y DemasiadasSolicitudesException si
     * pide esperar.
     */
    default String generar(String instrucciones, List<Turno> conversacion, List<Documento> documentos,
                           double temperatura) {
        return generar(null, instrucciones, conversacion, documentos, temperatura);
    }

    /** Igual, con otro modelo de Gemini (null: el configurado). */
    String generar(String version, String instrucciones, List<Turno> conversacion, List<Documento> documentos,
                   double temperatura);

    /** Un mensaje de la conversación: del socio o del modelo. */
    record Turno(boolean delSocio, String texto) {
    }

    /** Un archivo para que el modelo lo lea, vea o escuche. tipo: application/pdf, image/jpeg, audio/wav… */
    record Documento(String nombre, String tipo, byte[] contenido) {
    }
}
