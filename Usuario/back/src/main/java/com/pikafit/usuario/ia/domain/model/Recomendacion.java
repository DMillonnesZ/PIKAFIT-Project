package com.pikafit.usuario.ia.domain.model;

import java.time.Instant;
import java.util.List;

/**
 * El último análisis de los resultados médicos del socio.
 *
 * @param resumen      lo que importa de sus resultados para entrenar, en lenguaje claro
 * @param cuidados     indicaciones para entrenar (también las respeta el Coach IA)
 * @param recomendadas rutinas del gimnasio que le convienen, con el motivo
 * @param restringidas rutinas del gimnasio que podrían afectar su salud, con el motivo
 * @param resultados   códigos de los PDF analizados: si cambian, el análisis queda desactualizado
 * @param objetivo     lo que el socio dijo buscar (null si no lo indicó)
 */
public record Recomendacion(String resumen, List<String> cuidados, List<Motivo> recomendadas,
                            List<Motivo> restringidas, List<String> resultados, String objetivo,
                            Instant generadaEn) {

    /** Una rutina (por su código) y por qué se recomienda o se restringe. */
    public record Motivo(String rutina, String motivo) {
    }
}
