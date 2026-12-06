package com.pikafit.usuario.ia.infrastructure.web.dto.request;

import jakarta.validation.constraints.Pattern;

/** Lo que el socio busca (opcional): perdida_grasa, hipertrofia, movilidad, rehabilitacion o fuerza. */
public record RecomendacionRequest(
        @Pattern(regexp = "perdida_grasa|hipertrofia|movilidad|rehabilitacion|fuerza",
                message = "Elige un objetivo de la lista.")
        String objetivo) {
}
