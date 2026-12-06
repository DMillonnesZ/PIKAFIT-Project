package com.pikafit.usuario.parametro.api;

/** Fachada pública de Parámetros. */
public interface ParametroConsulta {

    /** El valor vigente: el que guardó el administrador o, si no lo cambió, el valor por defecto. */
    int valor(Parametro parametro);
}
