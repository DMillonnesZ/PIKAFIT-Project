package com.pikafit.usuario.clinica.infrastructure.web.dto.response;

import java.util.List;

/**
 * Cómo llegar a la clínica. origen: "ubicacion" (GPS) o "sede". Una opción por modo de viaje ("auto",
 * "transporte", "pie"); la que no está disponible trae solo su mensaje y el enlace a Google Maps.
 */
public record ComoLlegarResponse(
        String origen,
        Punto desde,
        Punto hasta,
        String mensaje,
        List<OpcionResponse> opciones) {

    /** Un extremo de la ruta: "Tu ubicación" o la sede, y la clínica. */
    public record Punto(String nombre, String direccion, double latitud, double longitud) {
    }

    /**
     * @param trazo        puntos [latitud, longitud] para dibujar la ruta en el mapa
     * @param indicaciones paso a paso, en orden
     */
    public record OpcionResponse(
            String modo,
            String nombre,
            boolean disponible,
            String duracionTexto,
            String distanciaTexto,
            List<double[]> trazo,
            List<IndicacionResponse> indicaciones,
            String mapaUrl,
            String mensaje) {
    }

    /** icono: "salida", "recto", "derecha", "izquierda", "vuelta", "ovalo" o "llegada". */
    public record IndicacionResponse(String texto, String distanciaTexto, String icono) {
    }
}
