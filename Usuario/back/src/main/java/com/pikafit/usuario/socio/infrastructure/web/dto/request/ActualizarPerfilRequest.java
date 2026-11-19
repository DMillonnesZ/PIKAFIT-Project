package com.pikafit.usuario.socio.infrastructure.web.dto.request;

import com.pikafit.usuario.socio.domain.service.ReglasPerfil;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Solo lo que el socio puede cambiar. Un campo que no se envía no se toca. El correo no está a propósito. */
public record ActualizarPerfilRequest(
        @Size(max = ReglasPerfil.MAXIMO_NOMBRE, message = "Puede tener como máximo 80 caracteres.")
        @Pattern(regexp = ReglasPerfil.PATRON_NOMBRE, message = "Usa solo letras y espacios.")
        String nombres,
        @Size(max = ReglasPerfil.MAXIMO_NOMBRE, message = "Puede tener como máximo 80 caracteres.")
        @Pattern(regexp = ReglasPerfil.PATRON_NOMBRE, message = "Usa solo letras y espacios.")
        String apellidos,
        @Size(max = 20, message = "Ingresa un teléfono válido (6 a 9 dígitos, con o sin +51).")
        String telefono) {
}
