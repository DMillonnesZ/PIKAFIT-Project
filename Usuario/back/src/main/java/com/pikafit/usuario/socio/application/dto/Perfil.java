package com.pikafit.usuario.socio.application.dto;

import com.pikafit.usuario.sede.api.SedeResumen;
import java.time.LocalDate;

/** El perfil del socio tal como lo arma el servicio (el controlador lo pasa a PerfilResponse). */
public record Perfil(
        String identificador,
        String nombres,
        String apellidos,
        String correo,
        String dni,
        String telefono,
        SedeResumen sede,
        String plan,
        LocalDate fechaInicio,
        LocalDate fechaFin) {
}
