package com.pikafit.usuario.cuenta.application;

/** Puerto hacia Google: valida el token que entrega el botón "Continuar con Google" de la app. */
public interface VerificadorGoogle {

    /** Lanza ErroresCuenta.GoogleInvalido si el token no es válido, es de otra app o el correo no está verificado. */
    IdentidadGoogle verificar(String idToken);

    record IdentidadGoogle(String sub, String correo) {
    }
}
