package com.pikafit.usuario.shared.exception;

import org.springframework.http.HttpStatus;

/** El registro buscado no existe (o no es del socio que pregunta). */
public class NoEncontradoException extends NegocioException {

    public NoEncontradoException() {
        this(Mensajes.NO_ENCONTRADO);
    }

    public NoEncontradoException(String mensaje) {
        super(HttpStatus.NOT_FOUND, "NO_ENCONTRADO", mensaje);
    }
}
