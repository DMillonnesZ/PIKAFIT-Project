package com.pikafit.usuario.cuenta.application.dto;

import java.time.Instant;
import java.util.List;

/** Lo que recibe la app al entrar: los dos tokens, quién es y qué le falta hacer antes de ver el inicio. */
public record SesionEmitida(
        String tokenAcceso,
        Instant accesoExpiraEn,
        String tokenRenovacion,
        Instant renovacionExpiraEn,
        EstadoSesion estado) {

    /** Datos del socio y pendientes ("terminos", luego "analisis"). */
    public record EstadoSesion(String identificador, String nombres, String apellidos, String correo,
                               List<String> pendientes) {
    }
}
