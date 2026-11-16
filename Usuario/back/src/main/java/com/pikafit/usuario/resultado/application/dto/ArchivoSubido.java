package com.pikafit.usuario.resultado.application.dto;

import org.springframework.core.io.InputStreamSource;

/** Un archivo que llega en la petición, sin atarse a la capa web (el contenido se lee cuando se necesita). */
public record ArchivoSubido(String nombre, long tamanoBytes, InputStreamSource contenido) {
}
