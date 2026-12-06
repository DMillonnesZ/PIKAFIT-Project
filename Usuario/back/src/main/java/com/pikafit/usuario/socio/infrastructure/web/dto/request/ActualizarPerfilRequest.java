package com.pikafit.usuario.socio.infrastructure.web.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Todo lo que el socio puede cambiar de su perfil (se envía el formulario completo): su teléfono y su ficha. Un dato
 * vacío o null se quita. Nombres, correo, sede y membresía los maneja el panel.
 */
public record ActualizarPerfilRequest(
        @NotNull(message = "Ingresa tu teléfono.")
        @Size(max = 20, message = "El teléfono debe tener 9 dígitos.")
        String telefono,
        LocalDate fechaNacimiento,
        Double pesoKg,
        Integer alturaCm,
        @Size(max = 30) String objetivo,
        @Size(max = 600, message = "Escribe como máximo 300 caracteres.") String alergias) {
}
