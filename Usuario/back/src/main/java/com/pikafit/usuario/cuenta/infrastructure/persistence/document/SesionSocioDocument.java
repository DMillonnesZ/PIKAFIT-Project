package com.pikafit.usuario.cuenta.infrastructure.persistence.document;

import java.time.Instant;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** Cómo está guardada una sesión en "sesiones_socio". Mongo la borra sola al vencer (índice TTL en expira_en). */
@Document("sesiones_socio")
public class SesionSocioDocument {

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

    public SesionSocioDocument(ObjectId id, ObjectId cuentaId, String tokenHash, Instant creadaEn, Instant expiraEn,
                               Instant revocadaEn) {
        this.id = id;
        this.cuentaId = cuentaId;
        this.tokenHash = tokenHash;
        this.creadaEn = creadaEn;
        this.expiraEn = expiraEn;
        this.revocadaEn = revocadaEn;
    }

    public ObjectId getId() {
        return id;
    }

    public ObjectId getCuentaId() {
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
