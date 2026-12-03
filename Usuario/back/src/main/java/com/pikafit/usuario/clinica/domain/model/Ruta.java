package com.pikafit.usuario.clinica.domain.model;

import java.util.List;

/** Una ruta calculada: cuánto mide, cuánto demora (sin tráfico), su trazo en el mapa y sus maniobras. */
public record Ruta(double distanciaMetros, double duracionSegundos, List<Coordenadas> trazo,
                   List<Maniobra> maniobras) {

    public Ruta {
        trazo = List.copyOf(trazo);
        maniobras = List.copyOf(maniobras);
    }
}
