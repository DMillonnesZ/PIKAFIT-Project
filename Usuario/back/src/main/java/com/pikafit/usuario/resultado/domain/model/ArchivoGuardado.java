package com.pikafit.usuario.resultado.domain.model;

import java.io.InputStream;

/** Un PDF guardado: sus datos y su contenido para leerlo. */
public record ArchivoGuardado(ResultadoMedico datos, InputStream contenido) {
}
