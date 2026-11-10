package com.pikafit.usuario.shared.exception;

import org.springframework.http.HttpStatus;

/** Falta la sesión o no es válida. */
public class NoAutenticadoException extends NegocioException {

    public NoAutenticadoException() {
        this(Mensajes.NO_AUTENTICADO);
    }

    public NoAutenticadoException(String mensaje) {
        super(HttpStatus.UNAUTHORIZED, "NO_AUTENTICADO", mensaje);
    }
}
