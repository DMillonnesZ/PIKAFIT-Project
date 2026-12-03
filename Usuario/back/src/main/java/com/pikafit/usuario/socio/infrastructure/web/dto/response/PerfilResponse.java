package com.pikafit.usuario.socio.infrastructure.web.dto.response;

import java.time.LocalDate;

/**
 * Perfil del socio para la app y la web. Lo que falta no se envía.
 *
 * @param edad     años cumplidos, calculados de fecha_nacimiento
 * @param imc      índice de masa corporal (peso / altura²) con un decimal
 * @param objetivo perdida_grasa, hipertrofia, movilidad, rehabilitacion o fuerza
 * @param fotoUrl  la foto como data URL, lista para un img
 */
public record PerfilResponse(
        String identificador,
        String nombres,
        String apellidos,
        String correo,
        String dni,
        String telefono,
        SedeResponse sede,
        MembresiaResponse membresia,
        LocalDate fechaNacimiento,
        Integer edad,
        Double pesoKg,
        Integer alturaCm,
        Double imc,
        String objetivo,
        String alergias,
        String fotoUrl) {

    public record SedeResponse(String identificador, String nombre) {
    }

    /** vigente: hoy está dentro de su membresía. */
    public record MembresiaResponse(String plan, LocalDate fechaInicio, LocalDate fechaFin, boolean vigente) {
    }
}
