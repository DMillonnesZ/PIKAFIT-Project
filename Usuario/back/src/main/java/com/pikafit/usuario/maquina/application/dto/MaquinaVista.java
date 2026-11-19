package com.pikafit.usuario.maquina.application.dto;

import com.pikafit.usuario.maquina.domain.model.Maquina;
import com.pikafit.usuario.maquina.domain.model.OpcionMaquina;
import java.util.List;

/** Una máquina con los nombres de su categoría y grupos musculares ya resueltos. */
public record MaquinaVista(Maquina maquina, OpcionMaquina categoria, List<OpcionMaquina> grupos) {
}
