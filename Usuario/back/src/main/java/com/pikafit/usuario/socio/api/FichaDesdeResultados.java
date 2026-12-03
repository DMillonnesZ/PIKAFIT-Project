package com.pikafit.usuario.socio.api;

/** Completa el perfil del socio con lo que la IA leyó de sus resultados médicos. */
public interface FichaDesdeResultados {

    /**
     * Llena solo los datos que el socio aún no completó (nacimiento, peso, altura y alergias); lo que ya escribió no se
     * toca y los valores fuera de rango se ignoran. El objetivo nunca sale de los resultados.
     */
    void completar(String socioId, FichaSocio leidos);
}
