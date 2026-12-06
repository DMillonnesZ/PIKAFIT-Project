package com.pikafit.usuario.asistencia.domain.model;

import java.time.Duration;
import java.time.Instant;

/** Pase de un solo uso del socio para registrar su asistencia en la sede. Solo se guarda el hash del token. */
public record PaseSocio(String socioId, String tokenHash, Instant creadoEn, Instant expira) {

    /** Lo que lleva el QR antes del token. */
    public static final String PREFIJO_QR = "pikafit:pase:";
    public static final Duration VIGENCIA = Duration.ofSeconds(60);

    public static PaseSocio nuevo(String socioId, String tokenHash, Instant ahora) {
        return new PaseSocio(socioId, tokenHash, ahora, ahora.plus(VIGENCIA));
    }
}
