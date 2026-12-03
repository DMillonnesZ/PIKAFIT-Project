package com.pikafit.usuario.ia.application.dto;

import java.util.List;

/**
 * El catálogo de rutinas del gimnasio (el que arma el panel) marcado con su último análisis.
 *
 * @param analizada ya analizó sus resultados con la IA alguna vez
 */
public record CatalogoDelSocio(boolean analizada, List<RutinaDelSocio> rutinas) {
}
