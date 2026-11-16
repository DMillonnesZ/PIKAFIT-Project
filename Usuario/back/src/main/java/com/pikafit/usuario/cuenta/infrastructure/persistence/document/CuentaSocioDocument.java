package com.pikafit.usuario.cuenta.infrastructure.persistence.document;

import java.time.Instant;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Cómo está guardada la cuenta en "cuentas_socio" (colección de la app). Contrato con el panel, que la lee para
 * mostrar el estado de la cuenta: socio_id, estado ("PENDIENTE"/"ACTIVA"), codigo.proposito, codigo.vence_en y
 * activada_en. Si se cambia uno de esos campos, hay que cambiar también socios/cuenta_app.py del panel.
 */
@Document("cuentas_socio")
public class CuentaSocioDocument {

    @Id
    private ObjectId id;
    @Indexed(unique = true)
    @Field("socio_id")
    private ObjectId socioId;
    private String correo;
    private String estado;
    @Field("contrasena_hash")
    private String contrasenaHash;
    private CodigoDocument codigo;
    private TerminosDocument terminos;
    @Indexed(unique = true, sparse = true)
    @Field("google_sub")
    private String googleSub;
    @Field("version_sesion")
    private int versionSesion;
    @Field("intentos_fallidos")
    private int intentosFallidos;
    @Field("bloqueada_hasta")
    private Instant bloqueadaHasta;
    @Field("activada_en")
    private Instant activadaEn;
    @Field("ultimo_acceso")
    private Instant ultimoAcceso;
    @Field("fecha_creacion")
    private Instant fechaCreacion;
    @Field("fecha_actualizacion")
    private Instant fechaActualizacion;
    @Version
    private Long revision;

    /** El código vigente: {"proposito": "ACTIVACION", "hash": "...", "intentos": 0, "enviado_en", "vence_en"}. */
    public record CodigoDocument(String proposito, String hash, int intentos,
                                 @Field("enviado_en") Instant enviadoEn, @Field("vence_en") Instant venceEn) {
    }

    /** Términos aceptados: {"version": 1, "aceptados_en": ...}. */
    public record TerminosDocument(int version, @Field("aceptados_en") Instant aceptadosEn) {
    }

    @SuppressWarnings("java:S107")  // es el documento completo
    public CuentaSocioDocument(ObjectId id, ObjectId socioId, String correo, String estado, String contrasenaHash,
                               CodigoDocument codigo, TerminosDocument terminos, String googleSub, int versionSesion,
                               int intentosFallidos, Instant bloqueadaHasta, Instant activadaEn, Instant ultimoAcceso,
                               Instant fechaCreacion, Instant fechaActualizacion, Long revision) {
        this.id = id;
        this.socioId = socioId;
        this.correo = correo;
        this.estado = estado;
        this.contrasenaHash = contrasenaHash;
        this.codigo = codigo;
        this.terminos = terminos;
        this.googleSub = googleSub;
        this.versionSesion = versionSesion;
        this.intentosFallidos = intentosFallidos;
        this.bloqueadaHasta = bloqueadaHasta;
        this.activadaEn = activadaEn;
        this.ultimoAcceso = ultimoAcceso;
        this.fechaCreacion = fechaCreacion;
        this.fechaActualizacion = fechaActualizacion;
        this.revision = revision;
    }

    public ObjectId getId() {
        return id;
    }

    public ObjectId getSocioId() {
        return socioId;
    }

    public String getCorreo() {
        return correo;
    }

    public String getEstado() {
        return estado;
    }

    public String getContrasenaHash() {
        return contrasenaHash;
    }

    public CodigoDocument getCodigo() {
        return codigo;
    }

    public TerminosDocument getTerminos() {
        return terminos;
    }

    public String getGoogleSub() {
        return googleSub;
    }

    public int getVersionSesion() {
        return versionSesion;
    }

    public int getIntentosFallidos() {
        return intentosFallidos;
    }

    public Instant getBloqueadaHasta() {
        return bloqueadaHasta;
    }

    public Instant getActivadaEn() {
        return activadaEn;
    }

    public Instant getUltimoAcceso() {
        return ultimoAcceso;
    }

    public Instant getFechaCreacion() {
        return fechaCreacion;
    }

    public Instant getFechaActualizacion() {
        return fechaActualizacion;
    }

    public Long getRevision() {
        return revision;
    }
}
