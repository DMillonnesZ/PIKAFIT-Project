package com.pikafit.usuario.socio.api;

import java.time.LocalDate;

/**
 * Lo que el socio cuenta de sí mismo en su perfil (sirve a la IA para cuidarlo). Cada dato puede faltar (null).
 *
 * @param objetivo uno de los objetivos de las rutinas: perdida_grasa, hipertrofia, movilidad, rehabilitacion, fuerza
 * @param alergias alergias o restricciones de comida, en sus palabras
 */
public record FichaSocio(LocalDate fechaNacimiento, Double pesoKg, Integer alturaCm, String objetivo,
                         String alergias) {
}
