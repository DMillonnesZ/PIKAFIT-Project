package com.pikafit.usuario.membresia.api;

import java.time.LocalDate;

/** Mismos estados y textos que el panel (socios/estados.py), salvo "inactivo": un socio inactivo no tiene sesión. */
public enum EstadoMembresia {

    VIGENTE("Activo"),
    POR_VENCER("Por vencer"),
    VENCIDA("Vencido"),
    POR_INICIAR("Por iniciar");

    private final String texto;

    EstadoMembresia(String texto) {
        this.texto = texto;
    }

    public String texto() {
        return texto;
    }

    public static EstadoMembresia de(LocalDate inicio, LocalDate fin, LocalDate hoy, int diasAviso) {
        if (inicio != null && inicio.isAfter(hoy)) {
            return POR_INICIAR;
        }
        if (fin == null || fin.isBefore(hoy)) {
            return VENCIDA;
        }
        return fin.isAfter(hoy.plusDays(diasAviso)) ? VIGENTE : POR_VENCER;
    }

    /** Si puede usar las funciones de socio (las que se restringen al vencer la membresía). */
    public boolean habilitada() {
        return this == VIGENTE || this == POR_VENCER;
    }
}
