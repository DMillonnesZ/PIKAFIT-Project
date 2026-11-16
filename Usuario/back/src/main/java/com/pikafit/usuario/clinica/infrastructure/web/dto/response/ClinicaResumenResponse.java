package com.pikafit.usuario.clinica.infrastructure.web.dto.response;

/** Una clínica en la lista de cercanas. Sin ubicación del socio no lleva distancia. */
public record ClinicaResumenResponse(
        String identificador,
        String nombre,
        String direccion,
        String distrito,
        Double latitud,
        Double longitud,
        Double distanciaKm,
        String distanciaTexto,
        String horarioResumen,
        boolean abiertaAhora,
        String fotoUrl) {
}
