package com.pikafit.usuario.cuenta.domain.model;

import java.time.Instant;

/** Qué versión de los términos y condiciones aceptó y cuándo (consentimiento expreso para datos de salud). */
public class Terminos {

    private int version;
    private Instant aceptadosEn;

    public Terminos(int version, Instant aceptadosEn) {
        this.version = version;
        this.aceptadosEn = aceptadosEn;
    }

    public int getVersion() {
        return version;
    }

    public Instant getAceptadosEn() {
        return aceptadosEn;
    }
}
