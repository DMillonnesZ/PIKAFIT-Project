package com.pikafit.usuario.shared.security;

/**
 * Lo implementa el módulo de la cuenta. En cada petición confirma que la sesión del token sigue vigente: la cuenta
 * no cerró todas sus sesiones (cambio de contraseña) y el socio sigue activo en el panel. Si es válida, devuelve
 * también la sede actual del socio.
 */
public interface ValidadorDeSesion {

    Validacion validar(String cuentaId, int versionSesion);

    enum EstadoSesion {
        VALIDA,
        INVALIDA,
        CUENTA_INACTIVA
    }

    record Validacion(EstadoSesion estado, String sedeId) {

        public static Validacion valida(String sedeId) {
            return new Validacion(EstadoSesion.VALIDA, sedeId);
        }

        public static Validacion de(EstadoSesion estado) {
            return new Validacion(estado, null);
        }
    }
}
