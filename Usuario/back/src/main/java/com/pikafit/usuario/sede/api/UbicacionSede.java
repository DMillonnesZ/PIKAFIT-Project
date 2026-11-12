package com.pikafit.usuario.sede.api;

/** Nombre y punto en el mapa de una sede. Las coordenadas son null si el panel aún no marcó el punto. */
public record UbicacionSede(String nombre, Double latitud, Double longitud) {

    public boolean tieneCoordenadas() {
        return latitud != null && longitud != null;
    }
}
