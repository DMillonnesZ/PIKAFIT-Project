package com.pikafit.usuario.clinica.application;

import com.pikafit.usuario.clinica.domain.Clinica;

/** Una clínica de la lista con su distancia al origen (null si no hay origen). */
public record ClinicaCercana(Clinica clinica, Double distanciaKm, boolean abiertaAhora) {
}
