package com.pikafit.usuario.socio.application.dto;

import com.pikafit.usuario.sede.api.SedeResumen;
import java.time.LocalDate;

/**
 * El perfil del socio tal como lo arma el servicio (el controlador lo pasa a PerfilResponse): sus datos del panel,
 * su membresía y su ficha (lo que completa él).
 *
 * @param vigente hoy está dentro de su membresía
 * @param edad    años cumplidos (null sin fecha de nacimiento)
 * @param imc     índice de masa corporal con un decimal (null sin peso o altura)
 * @param fotoUrl la foto como data URL (null si no subió una)
 */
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
        LocalDate fechaFin,
        boolean vigente,
        LocalDate fechaNacimiento,
        Integer edad,
        Double pesoKg,
        Integer alturaCm,
        Double imc,
        String objetivo,
        String alergias,
        String fotoUrl) {
}
