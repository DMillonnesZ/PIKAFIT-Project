package com.pikafit.usuario.ia.infrastructure.web.dto.response;

import java.util.List;

/**
 * Lo que ve "Rutina de hoy". Sin análisis, solo van disponible, con_resultados y desactualizada. Las rutinas que la IA
 * restringe no se envían: el socio no las ve.
 *
 * @param disponible     la IA está configurada en el servidor
 * @param conResultados  el socio ya subió resultados
 * @param desactualizada cambió sus resultados después del último análisis
 */
public record RecomendacionResponse(
        boolean disponible,
        boolean conResultados,
        boolean desactualizada,
        String resumen,
        List<String> cuidados,
        String objetivo,
        String objetivoTexto,
        String generadaEn,
        List<RutinaResponse> recomendadas) {

    /**
     * Una rutina del gimnasio con el motivo de la IA. portada_tipo: foto, gif o video. estado: recomendada o null (sin
     * análisis o la IA no la mencionó).
     */
    public record RutinaResponse(
            String codigo,
            String nombre,
            String descripcion,
            String objetivo,
            String objetivoTexto,
            String nivel,
            String nivelTexto,
            int duracionMinutos,
            int ejercicios,
            String portadaUrl,
            String portadaTipo,
            String estado,
            String motivo) {
    }
}
