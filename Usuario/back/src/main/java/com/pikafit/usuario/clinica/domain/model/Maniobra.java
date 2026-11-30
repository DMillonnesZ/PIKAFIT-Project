package com.pikafit.usuario.clinica.domain.model;

/**
 * Un tramo de la ruta tal como lo entrega el servicio de rutas: qué hacer al empezarlo (tipo y hacia dónde), por qué
 * vía sigue y cuánto mide hasta la siguiente maniobra.
 *
 * @param tipo         "depart", "turn", "new name", "continue", "roundabout", "fork", "end of road", "arrive"…
 * @param modificador  "left", "slight right", "straight", "uturn"… (null si no aplica)
 * @param via          nombre de la calle o avenida (null si no tiene)
 * @param salida       número de salida en un óvalo (null si no aplica)
 * @param rumbo        rumbo al salir, en grados desde el norte (0 a 359)
 */
public record Maniobra(String tipo, String modificador, String via, double distanciaMetros, Integer salida,
                       Integer rumbo) {
}
