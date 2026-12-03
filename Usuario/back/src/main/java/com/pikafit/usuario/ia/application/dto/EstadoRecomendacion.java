package com.pikafit.usuario.ia.application.dto;

import com.pikafit.usuario.ia.domain.model.Recomendacion;
import com.pikafit.usuario.ia.domain.model.RutinaCatalogo;
import java.util.Map;

/**
 * Lo que ve la pantalla "Rutina de hoy".
 *
 * @param disponible     la IA está configurada (GEMINI_API_KEY)
 * @param conResultados  el socio subió al menos un PDF de resultados
 * @param desactualizada subió o borró resultados después del último análisis
 * @param recomendacion  el último análisis (null si nunca se hizo)
 * @param rutinas        las rutinas del gimnasio por código, para mostrar las del análisis que aún existen
 */
public record EstadoRecomendacion(boolean disponible, boolean conResultados, boolean desactualizada,
                                  Recomendacion recomendacion, Map<String, RutinaCatalogo> rutinas) {
}
