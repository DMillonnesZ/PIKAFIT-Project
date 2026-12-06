package com.pikafit.usuario.ia.infrastructure.web.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * La conversación con el coach (la guarda la app), del mensaje más antiguo al más reciente. El último puede ir vacío
 * si el socio envía un audio o archivos. modelo es opcional: rapido (por defecto), equilibrado o profundo.
 */
public record CoachRequest(
        @NotEmpty(message = "Escribe tu pregunta.")
        @Size(max = 20, message = "La conversación es muy larga: empieza una nueva.")
        List<@Valid Mensaje> mensajes,
        @Pattern(regexp = "rapido|equilibrado|profundo", message = "Elige uno de los modelos del coach.")
        String modelo) {

    public record Mensaje(
            @NotBlank(message = "Indica quién escribió el mensaje.")
            @Pattern(regexp = "socio|coach", message = "El mensaje debe ser del socio o del coach.")
            String rol,
            @NotNull(message = "Falta el texto del mensaje.")
            @Size(max = 4000, message = "Un mensaje de la conversación es demasiado largo.")
            String texto) {
    }
}
