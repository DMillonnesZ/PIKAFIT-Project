package com.pikafit.usuario.cuenta.domain.model;

import java.time.Instant;

/** Código de 6 dígitos vigente de la cuenta (solo uno a la vez). Se guarda su hash, nunca el código. */
public class CodigoVerificacion {

    private PropositoCodigo proposito;
    private String hash;
    private int intentos;
    private Instant enviadoEn;
    private Instant venceEn;

    CodigoVerificacion(PropositoCodigo proposito, String hash, Instant enviadoEn, Instant venceEn) {
        this.proposito = proposito;
        this.hash = hash;
        this.enviadoEn = enviadoEn;
        this.venceEn = venceEn;
    }

    /** Rearma un código ya guardado (lo usa el adaptador de persistencia). */
    public static CodigoVerificacion restaurar(PropositoCodigo proposito, String hash, int intentos, Instant enviadoEn,
                                               Instant venceEn) {
        CodigoVerificacion codigo = new CodigoVerificacion(proposito, hash, enviadoEn, venceEn);
        codigo.intentos = intentos;
        return codigo;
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
