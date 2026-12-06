package com.pikafit.usuario.clinica.infrastructure.web.dto.response;

import java.util.List;

/** Detalle de la clínica: datos, horario de la semana, guía del chequeo y la ruta en Google Maps. */
public record DetalleClinicaResponse(
        String identificador,
        String nombre,
        String descripcion,
        String direccion,
        String distrito,
        String provincia,
        String departamento,
        Double latitud,
        Double longitud,
        String telefono,
        String correo,
        String fotoUrl,
        List<DiaResponse> horario,
        String horarioResumen,
        boolean abiertaAhora,
        List<String> guia,
        String mapaUrl,
        Double distanciaKm,
        String distanciaTexto) {

    /** Un día del horario: dia es la clave ("miercoles") y nombre el texto ("Miércoles"). */
    public record DiaResponse(String dia, String nombre, boolean abierto, String apertura, String cierre) {
    }
}
