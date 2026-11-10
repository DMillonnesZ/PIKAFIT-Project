package com.pikafit.usuario.shared.exception;

import org.springframework.http.HttpStatus;

/** El socio fue desactivado desde el panel: no puede usar la app hasta que lo reactiven. */
public class CuentaInactivaException extends NegocioException {

    public CuentaInactivaException() {
        this(Mensajes.CUENTA_INACTIVA);
    }

    public CuentaInactivaException(String mensaje) {
        super(HttpStatus.FORBIDDEN, "CUENTA_INACTIVA", mensaje);
    }
}
