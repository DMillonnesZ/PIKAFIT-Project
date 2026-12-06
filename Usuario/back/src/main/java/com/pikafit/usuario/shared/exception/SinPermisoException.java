package com.pikafit.usuario.shared.exception;

import org.springframework.http.HttpStatus;

/** Con sesión, pero sin permiso sobre ese recurso. */
public class SinPermisoException extends NegocioException {

    public SinPermisoException() {
        this(Mensajes.SIN_PERMISO);
    }

    public SinPermisoException(String mensaje) {
        super(HttpStatus.FORBIDDEN, "SIN_PERMISO", mensaje);
    }
}
