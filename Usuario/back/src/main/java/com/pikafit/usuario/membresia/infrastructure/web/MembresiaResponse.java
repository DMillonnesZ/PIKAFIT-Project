package com.pikafit.usuario.membresia.infrastructure.web;

import java.util.List;

/**
 * Membresía del socio. estado: vigente, por_vencer, vencida o por_iniciar; estado_texto y detalle son lo que se
 * muestra ("Por vencer" · "Vence en 5 días"). mensaje solo llega si el socio debe hacer algo (renovar).
 */
record MembresiaResponse(ActualResponse actual, List<HistorialResponse> historial) {

    record ActualResponse(String plan, String estado, String estadoTexto, String detalle, String mensaje,
                          String fechaInicio, String fechaFin, Integer diasRestantes) {
    }

    /** Cada plan tomado: "Alta" o "Renovación", con la duración y el precio de ese momento. */
    record HistorialResponse(String plan, String tipo, String duracionTexto, String precioTexto, String fechaInicio,
                             String fechaFin) {
    }
}
