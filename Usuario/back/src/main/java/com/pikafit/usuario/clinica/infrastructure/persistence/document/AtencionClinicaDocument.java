package com.pikafit.usuario.clinica.infrastructure.persistence.document;

import java.time.Instant;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Cómo está guardada una solicitud en "atenciones_clinica" (colección de la app). Contrato con el panel
 * (clinicas/persistencia/atenciones.py): lista las pendientes de su clínica por el DNI del socio y escribe solo
 * "qr" ({token_hash, expira, generado_por, generado_por_nombre}). La app escribe todo lo demás. Mongo borra solas
 * las pendientes que vencieron (índice TTL parcial creado en IndicesAtenciones); las atendidas quedan de historial.
 */
@Document("atenciones_clinica")
public class AtencionClinicaDocument {

    @Id
    private ObjectId id;
    @Indexed(name = "atencion_codigo", unique = true)
    private String codigo;
    @Field("socio_id")
    private ObjectId socioId;
    @Field("clinica_id")
    private ObjectId clinicaId;
    private String estado;
    @Field("creada_en")
    private Instant creadaEn;
    @Field("vence_en")
    private Instant venceEn;
    private QrDocument qr;
    @Field("atendida_en")
    private Instant atendidaEn;

    /** El QR que generó la recepción (lo escribe el panel). */
    public record QrDocument(@Field("token_hash") String tokenHash, Instant expira,
                             @Field("generado_por") String generadoPor,
                             @Field("generado_por_nombre") String generadoPorNombre) {
    }

    @SuppressWarnings("java:S107")  // es el documento completo
    public AtencionClinicaDocument(ObjectId id, String codigo, ObjectId socioId, ObjectId clinicaId, String estado,
                                   Instant creadaEn, Instant venceEn, QrDocument qr, Instant atendidaEn) {
        this.id = id;
        this.codigo = codigo;
        this.socioId = socioId;
        this.clinicaId = clinicaId;
        this.estado = estado;
        this.creadaEn = creadaEn;
        this.venceEn = venceEn;
        this.qr = qr;
        this.atendidaEn = atendidaEn;
    }

    public ObjectId getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public ObjectId getSocioId() {
        return socioId;
    }

    public ObjectId getClinicaId() {
        return clinicaId;
    }

    public String getEstado() {
        return estado;
    }

    public Instant getCreadaEn() {
        return creadaEn;
    }

    public Instant getVenceEn() {
        return venceEn;
    }

    public QrDocument getQr() {
        return qr;
    }

    public Instant getAtendidaEn() {
        return atendidaEn;
    }
}
