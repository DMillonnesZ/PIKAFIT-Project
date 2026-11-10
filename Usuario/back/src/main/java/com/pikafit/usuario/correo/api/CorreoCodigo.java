package com.pikafit.usuario.correo.api;

import java.time.Instant;

/**
 * Correo con un código de 6 dígitos.
 *
 * @param tipo ACTIVACION (bienvenida, la primera vez) o RECUPERACION (olvidó su contraseña)
 */
public record CorreoCodigo(String destino, String nombre, String codigo, Tipo tipo, Instant vence) {

    public enum Tipo {
        ACTIVACION,
        RECUPERACION
    }
}
