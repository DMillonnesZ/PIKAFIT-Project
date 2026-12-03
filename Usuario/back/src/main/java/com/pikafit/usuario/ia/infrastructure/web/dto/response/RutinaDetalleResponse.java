package com.pikafit.usuario.ia.infrastructure.web.dto.response;

import java.util.List;

/**
 * Una rutina de su sede con sus ejercicios. estado: recomendada o null (las restringidas no se abren); motivo: por qué (de la IA).
 * portada_tipo y medio_tipo: foto, gif o video.
 */
public record RutinaDetalleResponse(
        String codigo,
        String nombre,
        String descripcion,
        String objetivo,
        String objetivoTexto,
        String nivel,
        String nivelTexto,
        int duracionMinutos,
        String portadaUrl,
        String portadaTipo,
        String estado,
        String motivo,
        List<EjercicioResponse> ejercicios) {

    /** maquina y maquina_foto_url: la máquina de su sede con la que se hace (null si ya no existe). */
    public record EjercicioResponse(
            String nombre,
            String maquina,
            String maquinaFotoUrl,
            int series,
            String repeticiones,
            int descansoSegundos,
            String medioUrl,
            String medioTipo) {
    }
}
