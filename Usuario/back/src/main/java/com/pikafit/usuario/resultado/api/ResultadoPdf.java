package com.pikafit.usuario.resultado.api;

/** Un PDF de resultados con su contenido, para que otro módulo lo lea (el análisis con IA). */
public record ResultadoPdf(String codigo, String nombre, byte[] contenido) {
}
