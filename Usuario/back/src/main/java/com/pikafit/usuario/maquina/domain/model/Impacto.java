package com.pikafit.usuario.maquina.domain.model;

import java.util.Map;

/** Textos del impacto, iguales a maquinas/constantes.py del panel. */
public record Impacto(String codigo, String texto, String descripcion) {

    private static final Map<String, Impacto> TODOS = Map.of(
            "bajo", new Impacto("bajo", "Bajo impacto", "Guiada, sin carga en la columna"),
            "moderado", new Impacto("moderado", "Impacto moderado", "Carga o impacto controlado"),
            "alto", new Impacto("alto", "Alto impacto", "Carga en la columna o saltos"));

    public static Impacto de(String codigo) {
        return TODOS.getOrDefault(codigo, TODOS.get("bajo"));
    }
}
