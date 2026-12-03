package com.pikafit.usuario.shared.exception;

import org.springframework.http.HttpStatus;

/** El socio aún no completa su chequeo general: no puede entrar al espacio del socio. */
public class ChequeoPendienteException extends NegocioException {

    public ChequeoPendienteException() {
        super(HttpStatus.FORBIDDEN, "CHEQUEO_PENDIENTE", Mensajes.CHEQUEO_PENDIENTE);
    }
}
