package com.pikafit.usuario.ia.domain.service;

import com.pikafit.usuario.ia.domain.model.Recomendacion;
import com.pikafit.usuario.ia.domain.model.Recomendacion.Motivo;
import com.pikafit.usuario.ia.domain.model.RutinaCatalogo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Con rutinas en el catálogo, el socio siempre recibe recomendaciones: si la IA eligió menos de MINIMO_RECOMENDADAS,
 * se completan con las más seguras que no restringió (primero las de su objetivo, luego el nivel más bajo y la más
 * corta). Si la IA restringió todas, se le recomienda la más suave para hacerla con cuidado. Solo cuentan las rutinas
 * que siguen publicadas.
 */
public final class GarantiaRecomendadas {

    public static final int MINIMO_RECOMENDADAS = 2;
    static final String MOTIVO_OBJETIVO = "Va con tu objetivo y su nivel te deja avanzar respetando tus cuidados.";
    static final String MOTIVO_NIVEL = "Su nivel te deja entrenar con seguridad respetando tus cuidados.";
    static final String MOTIVO_CUIDADO = "Es la más suave del gimnasio: hazla a ritmo lento, sigue tus cuidados y "
            + "detente ante cualquier molestia.";
    private static final Map<String, Integer> ORDEN_NIVEL = Map.of("principiante", 0, "intermedio", 1, "avanzado", 2);

    private GarantiaRecomendadas() {
    }

    public static Recomendacion completar(Recomendacion analisis, List<RutinaCatalogo> catalogo) {
        if (analisis == null || catalogo.isEmpty()) {
            return analisis;
        }
        Set<String> publicadas = catalogo.stream().map(RutinaCatalogo::codigo).collect(Collectors.toSet());
        List<Motivo> restringidas = new ArrayList<>(analisis.restringidas().stream()
                .filter(motivo -> publicadas.contains(motivo.rutina())).toList());
        Set<String> vetadas = restringidas.stream().map(Motivo::rutina).collect(Collectors.toSet());
        // La restricción gana: una recomendada que también está restringida no cuenta
        List<Motivo> recomendadas = new ArrayList<>(analisis.recomendadas().stream()
                .filter(motivo -> publicadas.contains(motivo.rutina()) && !vetadas.contains(motivo.rutina())).toList());
        if (recomendadas.size() >= MINIMO_RECOMENDADAS) {
            return analisis;
        }
        Set<String> usadas = new HashSet<>();
        recomendadas.forEach(motivo -> usadas.add(motivo.rutina()));
        restringidas.forEach(motivo -> usadas.add(motivo.rutina()));
        Comparator<RutinaCatalogo> segura = Comparator
                .comparing((RutinaCatalogo rutina) -> Objects.equals(rutina.objetivo(), analisis.objetivo()) ? 0 : 1)
                .thenComparing(rutina -> ORDEN_NIVEL.getOrDefault(rutina.nivel(), 3))
                .thenComparingInt(RutinaCatalogo::duracionMinutos);
        catalogo.stream().filter(rutina -> !usadas.contains(rutina.codigo())).sorted(segura)
                .limit(MINIMO_RECOMENDADAS - recomendadas.size())
                .forEach(rutina -> recomendadas.add(new Motivo(rutina.codigo(),
                        Objects.equals(rutina.objetivo(), analisis.objetivo()) ? MOTIVO_OBJETIVO : MOTIVO_NIVEL)));
        if (recomendadas.isEmpty()) {
            // Todas restringidas: la más suave, con la indicación de hacerla con cuidado
            Comparator<RutinaCatalogo> suave = Comparator
                    .comparing((RutinaCatalogo rutina) -> ORDEN_NIVEL.getOrDefault(rutina.nivel(), 3))
                    .thenComparingInt(RutinaCatalogo::duracionMinutos);
            catalogo.stream().min(suave).ifPresent(rutina -> {
                restringidas.removeIf(motivo -> motivo.rutina().equals(rutina.codigo()));
                recomendadas.add(new Motivo(rutina.codigo(), MOTIVO_CUIDADO));
            });
        }
        return new Recomendacion(analisis.resumen(), analisis.cuidados(), List.copyOf(recomendadas),
                List.copyOf(restringidas), analisis.resultados(), analisis.objetivo(), analisis.generadaEn());
    }
}
