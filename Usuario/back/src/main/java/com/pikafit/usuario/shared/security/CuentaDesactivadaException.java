package com.pikafit.usuario.shared.security;

import org.springframework.security.core.AuthenticationException;

/** El token es válido, pero el panel desactivó al socio después de emitirlo. */
class CuentaDesactivadaException extends AuthenticationException {

    CuentaDesactivadaException() {
        super("Cuenta desactivada");
    }
}
