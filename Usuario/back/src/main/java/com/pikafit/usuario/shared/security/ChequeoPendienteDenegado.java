package com.pikafit.usuario.shared.security;

import org.springframework.security.access.AccessDeniedException;

/** Tiene sesión, pero aún no completa su chequeo general: el espacio del socio sigue cerrado. */
class ChequeoPendienteDenegado extends AccessDeniedException {

    ChequeoPendienteDenegado() {
        super("Chequeo general pendiente");
    }
}
