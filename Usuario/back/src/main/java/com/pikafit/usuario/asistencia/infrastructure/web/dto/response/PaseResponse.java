package com.pikafit.usuario.asistencia.infrastructure.web.dto.response;

import com.pikafit.usuario.asistencia.application.dto.PaseGenerado;
import java.time.Instant;

/** El texto del QR que la app dibuja, cuándo vence y cada cuántos segundos pedir uno nuevo. */
public record PaseResponse(String qr, Instant expiraEn, long segundos) {

    public static PaseResponse de(PaseGenerado pase) {
        return new PaseResponse(pase.qr(), pase.expiraEn(), pase.segundos());
    }
}
