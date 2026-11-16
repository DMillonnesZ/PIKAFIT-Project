package com.pikafit.usuario.cuenta.infrastructure.persistence.document;

import java.time.Instant;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Cómo está guardada una solicitud en "solicitudes_codigo_socio". Contrato con el panel: Django crea el documento
 * (socio_id, motivo, fecha_solicitud); aquí solo se escriben procesando_desde, atendida_en y resultado.
 */
@Document("solicitudes_codigo_socio")
public class SolicitudCodigoDocument {

    @Id
    private ObjectId id;
    @Field("socio_id")
    private ObjectId socioId;
    private String motivo;
    @Field("fecha_solicitud")
    private Instant fechaSolicitud;

    public ObjectId getId() {
        return id;
    }

    public ObjectId getSocioId() {
        return socioId;
    }

    public String getMotivo() {
        return motivo;
    }

    public Instant getFechaSolicitud() {
        return fechaSolicitud;
    }
}
