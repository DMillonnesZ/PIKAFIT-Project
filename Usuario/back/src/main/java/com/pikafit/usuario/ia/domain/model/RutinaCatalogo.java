package com.pikafit.usuario.ia.domain.model;

import java.util.List;
import java.util.Map;

/**
 * Una rutina publicada en la sede del socio, con lo que la IA necesita para juzgarla: objetivo, nivel, duración y,
 * de cada ejercicio, la máquina, su categoría, los grupos musculares y su impacto.
 *
 * @param codigo   código público de la rutina (el que la IA devuelve)
 * @param objetivo perdida_grasa, hipertrofia, movilidad, rehabilitacion o fuerza
 * @param nivel    principiante, intermedio o avanzado
 */
public record RutinaCatalogo(String codigo, String nombre, String descripcion, String objetivo, String nivel,
                             int duracionMinutos, String portada, String portadaTipo, List<Ejercicio> ejercicios) {

    private static final Map<String, String> OBJETIVOS = Map.of(
            "perdida_grasa", "Pérdida de grasa",
            "hipertrofia", "Hipertrofia",
            "movilidad", "Movilidad",
            "rehabilitacion", "Rehabilitación",
            "fuerza", "Fuerza");
    private static final Map<String, String> NIVELES = Map.of(
            "principiante", "Principiante",
            "intermedio", "Intermedio",
            "avanzado", "Avanzado");

    /**
     * @param impacto     bajo, moderado o alto (el de la máquina)
     * @param maquinaFoto archivo de la foto de la máquina (vacío si no tiene)
     * @param medio       foto, GIF o video del ejercicio (vacío si no tiene); medioTipo: foto, gif o video
     */
    public record Ejercicio(String nombre, String maquina, String categoria, List<String> grupos, String impacto,
                            int series, String repeticiones, int descansoSegundos, String maquinaFoto, String medio,
                            String medioTipo) {
    }

    /** La portada de la rutina; si no tiene, la del primer ejercicio que tenga foto, GIF o video. */
    public Ejercicio portadaDeEjercicio() {
        return portada.isBlank() ? ejercicios.stream().filter(ejercicio -> !ejercicio.medio().isBlank())
                .findFirst().orElse(null) : null;
    }

    public static boolean objetivoValido(String objetivo) {
        return objetivo != null && OBJETIVOS.containsKey(objetivo);
    }

    public static String objetivoTexto(String objetivo) {
        return objetivo == null ? null : OBJETIVOS.getOrDefault(objetivo, objetivo);
    }

    public static String nivelTexto(String nivel) {
        return nivel == null ? null : NIVELES.getOrDefault(nivel, nivel);
    }
}
