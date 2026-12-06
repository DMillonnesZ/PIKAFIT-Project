package com.pikafit.usuario.resultado.domain.model;

import java.time.Instant;

/** Un PDF de resultados del socio (los datos, no el contenido). codigo es su identificador público. */
public record ResultadoMedico(String codigo, String nombre, long tamanoBytes, Instant subidoEn) {
}
