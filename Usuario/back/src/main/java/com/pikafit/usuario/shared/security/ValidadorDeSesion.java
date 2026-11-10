package com.pikafit.usuario.shared.security;

/**
 * Lo implementa el módulo de la cuenta. En cada petición confirma que la sesión del token sigue vigente: la cuenta
 * no cerró todas sus sesiones (cambio de contraseña) y el socio sigue activo en el panel.
 */
public interface ValidadorDeSesion {

    EstadoSesion validar(String cuentaId, int versionSesion);

    enum EstadoSesion {
        VALIDA,
        INVALIDA,
        CUENTA_INACTIVA
    }
}
