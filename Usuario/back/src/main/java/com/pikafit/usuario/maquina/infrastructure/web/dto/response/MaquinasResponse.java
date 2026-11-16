package com.pikafit.usuario.maquina.infrastructure.web.dto.response;

import java.util.List;

/** Máquinas de la sede y los filtros posibles (solo categorías y grupos que tiene alguna máquina). */
public record MaquinasResponse(int total, List<FiltroResponse> categorias, List<FiltroResponse> grupos,
                        List<MaquinaResponse> maquinas) {

    /** Se envía tal cual en ?categoria= o ?grupo= para filtrar. */
    public record FiltroResponse(String identificador, String nombre) {
    }
}
