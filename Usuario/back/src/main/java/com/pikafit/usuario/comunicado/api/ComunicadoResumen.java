package com.pikafit.usuario.comunicado.api;

/** Un comunicado en una lista corta (el inicio de la app). tipo: aviso, promocion, evento o mantenimiento. */
public record ComunicadoResumen(String identificador, String titulo, String tipo, String tipoTexto,
                                String fechaTexto, String foto) {
}
