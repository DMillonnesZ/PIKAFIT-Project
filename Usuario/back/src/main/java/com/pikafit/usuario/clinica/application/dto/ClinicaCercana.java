package com.pikafit.usuario.clinica.application.dto;

import com.pikafit.usuario.clinica.domain.model.Clinica;

/** Una clínica de la lista con su distancia al origen (null si no hay origen). */
public record ClinicaCercana(Clinica clinica, Double distanciaKm, boolean abiertaAhora) {
}
