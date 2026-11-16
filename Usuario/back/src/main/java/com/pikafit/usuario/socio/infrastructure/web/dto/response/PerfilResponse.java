package com.pikafit.usuario.socio.infrastructure.web.dto.response;

import java.time.LocalDate;

/** Perfil del socio para la app y la web. */
public record PerfilResponse(
        String identificador,
        String nombres,
        String apellidos,
        String correo,
        String dni,
        String telefono,
        SedeResponse sede,
        MembresiaResponse membresia) {

    public record SedeResponse(String identificador, String nombre) {
    }

    public record MembresiaResponse(String plan, LocalDate fechaInicio, LocalDate fechaFin) {
    }
}
