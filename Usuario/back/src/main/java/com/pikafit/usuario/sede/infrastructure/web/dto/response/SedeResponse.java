package com.pikafit.usuario.sede.infrastructure.web.dto.response;

/** Una sede del gimnasio con su horario, contacto y cómo llegar. */
public record SedeResponse(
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
        String telefonoSecundario,
        String correo,
        String horario,
        boolean abiertaAhora,
        boolean esMiSede,
        String fotoUrl,
        String mapaUrl) {
}
