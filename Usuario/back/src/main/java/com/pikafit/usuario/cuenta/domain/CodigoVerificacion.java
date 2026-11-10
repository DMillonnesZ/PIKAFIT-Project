package com.pikafit.usuario.cuenta.domain;

import java.time.Instant;
import org.springframework.data.mongodb.core.mapping.Field;

/** Código de 6 dígitos vigente de la cuenta (solo uno a la vez). Se guarda su hash, nunca el código. */
public class CodigoVerificacion {

    private PropositoCodigo proposito;
    private String hash;
    private int intentos;
    @Field("enviado_en")
    private Instant enviadoEn;
    @Field("vence_en")
    private Instant venceEn;

    protected CodigoVerificacion() {
        // para Spring Data
    }

    CodigoVerificacion(PropositoCodigo proposito, String hash, Instant enviadoEn, Instant venceEn) {
        this.proposito = proposito;
        this.hash = hash;
        this.enviadoEn = enviadoEn;
        this.venceEn = venceEn;
    }

    public boolean vencido(Instant ahora) {
        return !venceEn.isAfter(ahora);
    }

    void sumarIntento() {
        intentos++;
    }

    public PropositoCodigo getProposito() {
        return proposito;
    }

    public String getHash() {
        return hash;
    }

    public int getIntentos() {
        return intentos;
    }

    public Instant getEnviadoEn() {
        return enviadoEn;
    }

    public Instant getVenceEn() {
        return venceEn;
    }
}
