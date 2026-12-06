package com.pikafit.usuario.cuenta.domain.model;

import java.time.Instant;

/**
 * Una sesión abierta (un celular o un navegador). Guarda el hash del token de renovación, nunca el token. Al
 * renovar se revoca y se crea otra: si alguien reusa un token ya revocado, se cierran todas las sesiones de la
 * cuenta. Modelo del dominio: no sabe cómo ni dónde se guarda.
 */
public class SesionSocio {

    private final String id;
    private final String cuentaId;
    private final String tokenHash;
    private final Instant creadaEn;
    private final Instant expiraEn;
    private Instant revocadaEn;

    /** Una sesión nueva (aún sin guardar). */
    public SesionSocio(String cuentaId, String tokenHash, Instant creadaEn, Instant expiraEn) {
        this(null, cuentaId, tokenHash, creadaEn, expiraEn, null);
    }

    /** Rearma una sesión ya guardada (lo usa el adaptador de persistencia). */
    public SesionSocio(String id, String cuentaId, String tokenHash, Instant creadaEn, Instant expiraEn,
                       Instant revocadaEn) {
        this.id = id;
        this.cuentaId = cuentaId;
        this.tokenHash = tokenHash;
        this.creadaEn = creadaEn;
        this.expiraEn = expiraEn;
        this.revocadaEn = revocadaEn;
    }

    public boolean vigente(Instant ahora) {
        return revocadaEn == null && expiraEn.isAfter(ahora);
    }

    public void revocar(Instant ahora) {
        revocadaEn = ahora;
    }

    public String getId() {
        return id;
    }

    public String getCuentaId() {
        return cuentaId;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getCreadaEn() {
        return creadaEn;
    }

    public Instant getExpiraEn() {
        return expiraEn;
    }

    public Instant getRevocadaEn() {
        return revocadaEn;
    }
}
