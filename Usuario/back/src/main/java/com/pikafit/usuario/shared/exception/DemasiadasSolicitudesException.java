package com.pikafit.usuario.shared.exception;

import org.springframework.http.HttpStatus;

/** Demasiados intentos seguidos: hay que esperar un momento. */
public class DemasiadasSolicitudesException extends NegocioException {

    public DemasiadasSolicitudesException() {
        this(Mensajes.DEMASIADAS_SOLICITUDES);
    }

    public DemasiadasSolicitudesException(String mensaje) {
        super(HttpStatus.TOO_MANY_REQUESTS, "DEMASIADAS_SOLICITUDES", mensaje);
    }
}
