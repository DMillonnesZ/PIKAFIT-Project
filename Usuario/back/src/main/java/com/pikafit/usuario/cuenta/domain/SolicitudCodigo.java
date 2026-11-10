package com.pikafit.usuario.cuenta.domain;

import java.time.Instant;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Pedido del panel para enviar el código de activación a un socio (al registrarlo o con "Reenviar código").
 * Contrato con el panel: Django crea el documento; aquí solo se escriben procesando_desde, atendida_en y
 * resultado.
 */
@Document("solicitudes_codigo_socio")
public class SolicitudCodigo {

    @Id
    private ObjectId id;
    @Field("socio_id")
    private ObjectId socioId;
    private String motivo;
    @Field("fecha_solicitud")
    private Instant fechaSolicitud;
    @Field("procesando_desde")
    private Instant procesandoDesde;
    @Field("atendida_en")
    private Instant atendidaEn;
    private String resultado;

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

    public Instant getAtendidaEn() {
        return atendidaEn;
    }

    public String getResultado() {
        return resultado;
    }
}
