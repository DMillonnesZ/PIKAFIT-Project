package com.pikafit.usuario.cuenta.infrastructure.persistence.document;

import java.time.Instant;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Cómo están guardados los fallos de inicio de sesión en "intentos_acceso_socio" (colección de la app). Uno por
 * correo + IP (ip vacía = todas las IP). Mongo borra solos los vencidos: índice TTL en "expira".
 */
@Document("intentos_acceso_socio")
@CompoundIndex(name = "intento_correo_ip", def = "{'correo': 1, 'ip': 1}", unique = true)
public class IntentosAccesoDocument {

    @Id
    private ObjectId id;
    private String correo;
    private String ip;
    private int fallidos;
    @Field("ultimo_fallo")
    private Instant ultimoFallo;
    @Field("bloqueado_hasta")
    private Instant bloqueadoHasta;
    @Indexed(name = "intento_caduca", expireAfter = "0s")
    private Instant expira;

    public IntentosAccesoDocument(ObjectId id, String correo, String ip, int fallidos, Instant ultimoFallo,
                                  Instant bloqueadoHasta, Instant expira) {
        this.id = id;
        this.correo = correo;
        this.ip = ip;
        this.fallidos = fallidos;
        this.ultimoFallo = ultimoFallo;
        this.bloqueadoHasta = bloqueadoHasta;
        this.expira = expira;
    }

    public ObjectId getId() {
        return id;
    }

    public String getCorreo() {
        return correo;
    }

    public String getIp() {
        return ip;
    }

    public int getFallidos() {
        return fallidos;
    }

    public Instant getUltimoFallo() {
        return ultimoFallo;
    }

    public Instant getBloqueadoHasta() {
        return bloqueadoHasta;
    }

    public Instant getExpira() {
        return expira;
    }
}
