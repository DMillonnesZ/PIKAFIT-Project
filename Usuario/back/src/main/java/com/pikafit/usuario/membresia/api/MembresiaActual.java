package com.pikafit.usuario.membresia.api;

import java.time.LocalDate;

/**
 * La membresía actual con sus textos listos: detalle ("Vence en 5 días", "Vigente hasta el 30/11/2026") y, si
 * hace falta, un mensaje con lo que debe hacer el socio (renovar en su sede). diasRestantes es null si ya venció o
 * aún no empieza.
 */
public record MembresiaActual(String plan, EstadoMembresia estado, String detalle, String mensaje,
                              LocalDate fechaInicio, LocalDate fechaFin, Integer diasRestantes) {
}
