package com.pikafit.usuario.maquina.application.dto;

import com.pikafit.usuario.maquina.domain.model.OpcionMaquina;
import java.util.List;

/** Las máquinas (ya filtradas) y las categorías y grupos disponibles para filtrar. */
public record MaquinasDeLaSede(List<MaquinaVista> maquinas, List<OpcionMaquina> categorias,
                               List<OpcionMaquina> grupos) {
}
