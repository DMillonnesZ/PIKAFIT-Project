package com.pikafit.usuario.ia.infrastructure.web.dto.response;

import com.pikafit.usuario.ia.infrastructure.web.dto.response.RecomendacionResponse.RutinaResponse;
import java.util.List;

/**
 * Las rutinas que el panel publica para todo el gimnasio, de la más nueva a la más antigua.
 *
 * @param analizada ya analizó sus resultados con la IA: las recomendadas traen estado; las que restringe no vienen
 */
public record CatalogoResponse(boolean analizada, List<RutinaResponse> rutinas) {
}
