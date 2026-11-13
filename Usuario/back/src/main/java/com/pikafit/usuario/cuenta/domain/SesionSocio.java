package com.pikafit.usuario.cuenta.domain;

import java.time.Instant;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Una sesión abierta (un celular o un navegador). Guarda el hash del token de renovación; Mongo la borra sola
 * cuando vence (índice TTL). Al renovar se revoca y se crea otra: si alguien reusa un token ya revocado, se
 * cierran todas las sesiones de la cuenta.
 */
@Document("sesiones_socio")
public class SesionSocio {

    @Id
    private ObjectId id;
    @Indexed
    @Field("cuenta_id")
    private ObjectId cuentaId;
    @Indexed(unique = true)
    @Field("token_hash")
    private String tokenHash;
    @Field("creada_en")
    private Instant creadaEn;
    @Indexed(expireAfter = "0s")
    @Field("expira_en")
    private Instant expiraEn;
    @Field("revocada_en")
    private Instant revocadaEn;

    protected SesionSocio() {
        // para Spring Data
    }

    public SesionSocio(ObjectId cuentaId, String tokenHash, Instant creadaEn, Instant expiraEn) {
        this.cuentaId = cuentaId;
        this.tokenHash = tokenHash;
        this.creadaEn = creadaEn;
        this.expiraEn = expiraEn;
    }

    public boolean vigente(Instant ahora) {
        return revocadaEn == null && expiraEn.isAfter(ahora);
    }

    public void revocar(Instant ahora) {
        revocadaEn = ahora;
    }

    public ObjectId getId() {
        return id;
    }

    public ObjectId getCuentaId() {
        return cuentaId;
    }

    public Instant getExpiraEn() {
        return expiraEn;
    }

    public Instant getRevocadaEn() {
        return revocadaEn;
    }
}
