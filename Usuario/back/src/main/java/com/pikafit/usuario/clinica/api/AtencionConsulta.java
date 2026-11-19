package com.pikafit.usuario.clinica.api;

import java.time.Instant;
import java.util.Optional;

/** Fachada pública de la atención en clínica: la usa la cuenta para saber qué le falta al socio antes del inicio. */
public interface AtencionConsulta {

    /** Cuándo fue atendido por última vez en una clínica afiliada (vacío si nunca). */
    Optional<Instant> ultimaAtendida(String socioId);
}
