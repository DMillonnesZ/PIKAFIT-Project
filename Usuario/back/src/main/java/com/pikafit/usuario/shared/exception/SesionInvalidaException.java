package com.pikafit.usuario.shared.exception;

import org.springframework.http.HttpStatus;

/** El token no sirve: vencido, alterado o de una sesión ya cerrada. */
public class SesionInvalidaException extends NegocioException {

    public SesionInvalidaException() {
        this(Mensajes.SESION_INVALIDA);
    }

    public SesionInvalidaException(String mensaje) {
        super(HttpStatus.UNAUTHORIZED, "SESION_INVALIDA", mensaje);
    }
}
