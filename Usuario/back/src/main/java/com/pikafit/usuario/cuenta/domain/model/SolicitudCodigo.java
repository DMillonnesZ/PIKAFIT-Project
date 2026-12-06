package com.pikafit.usuario.cuenta.domain.model;

import java.time.Instant;

/**
 * Pedido del panel para enviar el código de activación a un socio (al registrarlo o con "Reenviar código").
 * Modelo del dominio: no sabe cómo ni dónde se guarda.
 */
public record SolicitudCodigo(String id, String socioId, String motivo, Instant fechaSolicitud) {

    /** Resultados que el panel muestra en el detalle del socio. */
    public static final String ENVIADO = "enviado";
    public static final String YA_ACTIVA = "ya_activa";
    public static final String SOCIO_NO_DISPONIBLE = "socio_no_disponible";
}
