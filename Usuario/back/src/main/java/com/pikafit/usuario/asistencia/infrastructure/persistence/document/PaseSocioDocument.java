package com.pikafit.usuario.asistencia.infrastructure.persistence.document;

import java.time.Instant;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Cómo está guardado un pase en "pases_socio". Contrato con el panel (asistencias/persistencia/pases.py): busca por
 * token_hash, exige expira > ahora y usado_en vacío, y escribe usado_en y usado_en_sede al registrar la asistencia.
 * Mongo borra solos los pases vencidos (índice TTL en expira).
 */
@Document("pases_socio")
public class PaseSocioDocument {

    @Id
    private ObjectId id;
    @Indexed(name = "pase_socio")
    @Field("socio_id")
    private ObjectId socioId;
    @Indexed(name = "pase_token", unique = true)
    @Field("token_hash")
    private String tokenHash;
    @Field("creado_en")
    private Instant creadoEn;
    @Indexed(name = "pase_caduca", expireAfter = "0s")
    private Instant expira;
    @Field("usado_en")
    private Instant usadoEn;

    public PaseSocioDocument(ObjectId id, ObjectId socioId, String tokenHash, Instant creadoEn, Instant expira,
                             Instant usadoEn) {
        this.id = id;
        this.socioId = socioId;
        this.tokenHash = tokenHash;
        this.creadoEn = creadoEn;
        this.expira = expira;
        this.usadoEn = usadoEn;
    }

    public ObjectId getId() {
        return id;
    }

    public ObjectId getSocioId() {
        return socioId;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }

    public Instant getExpira() {
        return expira;
    }

    public Instant getUsadoEn() {
        return usadoEn;
    }
}
