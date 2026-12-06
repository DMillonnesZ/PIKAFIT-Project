package com.pikafit.usuario.comunicado.domain.repository;

import java.time.Instant;
import java.util.Optional;

/** Hasta cuándo vio el socio sus comunicados (para contar los no leídos). */
public interface LecturaRepository {

    Optional<Instant> vistosHasta(String socioId);

    void marcarVistos(String socioId, Instant momento);
}
