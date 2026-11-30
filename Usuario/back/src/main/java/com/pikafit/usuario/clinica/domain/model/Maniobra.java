package com.pikafit.usuario.clinica.domain.model;

/**
 * Un tramo de la ruta tal como lo entrega el servicio de rutas: qué hacer al empezarlo (tipo y hacia dónde), por qué
 * vía sigue y cuánto mide hasta la siguiente maniobra.
 *
 * @param tipo         "depart", "turn", "new name", "continue", "roundabout", "fork", "end of road", "arrive",
 *                     "transit" (subir a un bus o al metro)…
 * @param modificador  "left", "slight right", "straight", "uturn"… (null si no aplica)
 * @param via          nombre de la calle o avenida (null si no tiene)
 * @param salida       número de salida en un óvalo (null si no aplica)
 * @param rumbo        rumbo al salir, en grados desde el norte (0 a 359)
 * @param instruccion  indicación ya redactada en español por el servicio (Google); null si hay que redactarla
 */
public record Maniobra(String tipo, String modificador, String via, double distanciaMetros, Integer salida,
                       Integer rumbo, String instruccion) {

    /** Maniobra sin redactar (OSRM): Indicaciones arma el texto. */
    public Maniobra(String tipo, String modificador, String via, double distanciaMetros, Integer salida,
                    Integer rumbo) {
        this(tipo, modificador, via, distanciaMetros, salida, rumbo, null);
    }
}
