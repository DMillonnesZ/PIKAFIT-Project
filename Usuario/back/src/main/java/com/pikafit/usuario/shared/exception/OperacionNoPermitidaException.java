package com.pikafit.usuario.shared.exception;

import org.springframework.http.HttpStatus;

/** La acción es válida en general, pero no en el estado actual (por ejemplo, entrar sin haber aceptado los términos). */
public class OperacionNoPermitidaException extends NegocioException {

    public OperacionNoPermitidaException(String mensaje) {
        super(HttpStatus.CONFLICT, "OPERACION_NO_PERMITIDA", mensaje);
    }
}
