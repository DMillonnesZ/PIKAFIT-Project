package com.pikafit.usuario.cuenta.domain;

import java.time.Instant;
import org.springframework.data.mongodb.core.mapping.Field;

/** Qué versión de los términos y condiciones aceptó y cuándo (consentimiento expreso para datos de salud). */
public class Terminos {

    private int version;
    @Field("aceptados_en")
    private Instant aceptadosEn;

    protected Terminos() {
        // para Spring Data
    }

    Terminos(int version, Instant aceptadosEn) {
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
