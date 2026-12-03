package com.pikafit.usuario.ia.application.dto;

import com.pikafit.usuario.ia.domain.model.Recomendacion;
import com.pikafit.usuario.ia.domain.model.RutinaCatalogo;

/**
 * Una rutina del catálogo del gimnasio con lo que dijo la IA de ella en su último análisis.
 *
 * @param estado recomendada, restringida o null (sin análisis o la IA no la mencionó)
 * @param motivo por qué la IA la recomienda o la restringe (null si no hay estado)
 */
public record RutinaDelSocio(RutinaCatalogo rutina, String estado, String motivo) {

    public static final String RECOMENDADA = "recomendada";
    public static final String RESTRINGIDA = "restringida";

    /** La IA la restringe por su salud: no se le muestra. */
    public boolean restringida() {
        return RESTRINGIDA.equals(estado);
    }

    /** La restricción gana: si la IA la puso en las dos listas, se evita. */
    public static RutinaDelSocio de(RutinaCatalogo rutina, Recomendacion analisis) {
        if (analisis != null) {
            for (Recomendacion.Motivo motivo : analisis.restringidas()) {
                if (motivo.rutina().equals(rutina.codigo())) {
                    return new RutinaDelSocio(rutina, RESTRINGIDA, motivo.motivo());
                }
            }
            for (Recomendacion.Motivo motivo : analisis.recomendadas()) {
                if (motivo.rutina().equals(rutina.codigo())) {
                    return new RutinaDelSocio(rutina, RECOMENDADA, motivo.motivo());
                }
            }
        }
        return new RutinaDelSocio(rutina, null, null);
    }
}
