package com.pikafit.usuario.asistencia.application.dto;

import java.time.Instant;

/** Texto del QR (la app lo dibuja) y hasta cuándo sirve. */
public record PaseGenerado(String qr, Instant expiraEn, long segundos) {
}
