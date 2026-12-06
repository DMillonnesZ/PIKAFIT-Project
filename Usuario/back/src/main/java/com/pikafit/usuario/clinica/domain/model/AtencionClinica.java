package com.pikafit.usuario.clinica.domain.model;

import java.time.Instant;

/**
 * Solicitud de atención del socio en una clínica afiliada. Nace PENDIENTE cuando el socio la pide en la app y vale
 * hasta el final del día. En la clínica, la recepción busca al socio por su DNI y genera un QR (el panel escribe
 * qrHash y qrExpira); el socio lo escanea con la app y queda ATENDIDA.
 */
public class AtencionClinica {

    public enum Estado { PENDIENTE, ATENDIDA }

    /** Lo que lleva el QR que genera la recepción antes del token. */
    public static final String PREFIJO_QR = "pikafit:atencion:";

    private final String codigo;
    private final String socioId;
    private final String clinicaId;
    private Estado estado;
    private final Instant creadaEn;
    private final Instant venceEn;
    private final String qrHash;
    private final Instant qrExpira;
    private Instant atendidaEn;

    @SuppressWarnings("java:S107")  // es el estado completo
    public AtencionClinica(String codigo, String socioId, String clinicaId, Estado estado, Instant creadaEn,
                           Instant venceEn, String qrHash, Instant qrExpira, Instant atendidaEn) {
        this.codigo = codigo;
        this.socioId = socioId;
        this.clinicaId = clinicaId;
        this.estado = estado;
        this.creadaEn = creadaEn;
        this.venceEn = venceEn;
        this.qrHash = qrHash;
        this.qrExpira = qrExpira;
        this.atendidaEn = atendidaEn;
    }

    public static AtencionClinica nueva(String codigo, String socioId, String clinicaId, Instant ahora,
                                        Instant venceEn) {
        return new AtencionClinica(codigo, socioId, clinicaId, Estado.PENDIENTE, ahora, venceEn, null, null, null);
    }

    public boolean pendiente(Instant ahora) {
        return estado == Estado.PENDIENTE && venceEn.isAfter(ahora);
    }

    /** El QR que muestra la recepción es el de esta solicitud y sigue vigente. */
    public boolean aceptaQr(String hash, Instant ahora) {
        return pendiente(ahora) && qrHash != null && qrHash.equals(hash) && qrExpira != null
                && qrExpira.isAfter(ahora);
    }

    public void atender(Instant ahora) {
        estado = Estado.ATENDIDA;
        atendidaEn = ahora;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getSocioId() {
        return socioId;
    }

    public String getClinicaId() {
        return clinicaId;
    }

    public Estado getEstado() {
        return estado;
    }

    public Instant getCreadaEn() {
        return creadaEn;
    }

    public Instant getVenceEn() {
        return venceEn;
    }

    public String getQrHash() {
        return qrHash;
    }

    public Instant getQrExpira() {
        return qrExpira;
    }

    public Instant getAtendidaEn() {
        return atendidaEn;
    }
}
