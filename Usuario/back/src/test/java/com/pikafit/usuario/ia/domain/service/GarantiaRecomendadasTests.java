package com.pikafit.usuario.ia.domain.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.pikafit.usuario.ia.domain.model.Recomendacion;
import com.pikafit.usuario.ia.domain.model.Recomendacion.Motivo;
import com.pikafit.usuario.ia.domain.model.RutinaCatalogo;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Con rutinas en el gimnasio, el socio siempre tiene rutinas recomendadas. */
class GarantiaRecomendadasTests {

    private static final List<RutinaCatalogo> CATALOGO = List.of(
            rutina("hiit", "perdida_grasa", "avanzado", 30), rutina("yoga", "movilidad", "principiante", 40),
            rutina("cardio", "perdida_grasa", "principiante", 35), rutina("fuerza", "fuerza", "intermedio", 50),
            rutina("estira", "movilidad", "principiante", 20));

    @Test
    void sinRecomendadasCompletaConLasMasSegurasDeSuObjetivoPrimero() {
        Recomendacion completa = GarantiaRecomendadas.completar(analisis(List.of(),
                List.of(new Motivo("hiit", "Mucho impacto.")), "perdida_grasa"), CATALOGO);
        assertThat(completa.recomendadas()).extracting(Motivo::rutina).containsExactly("cardio", "estira");
        assertThat(completa.recomendadas().getFirst().motivo()).isEqualTo(GarantiaRecomendadas.MOTIVO_OBJETIVO);
        assertThat(completa.recomendadas().get(1).motivo()).isEqualTo(GarantiaRecomendadas.MOTIVO_NIVEL);
        assertThat(completa.restringidas()).extracting(Motivo::rutina).containsExactly("hiit");
    }

    @Test
    void conUnaRecomendadaAgregaOtraYConDosLaDejaIgual() {
        Recomendacion una = analisis(List.of(new Motivo("yoga", "Suave.")), List.of(), null);
        assertThat(GarantiaRecomendadas.completar(una, CATALOGO).recomendadas()).extracting(Motivo::rutina)
                .containsExactly("yoga", "estira");
        Recomendacion dos = analisis(List.of(new Motivo("yoga", "x"), new Motivo("fuerza", "y")), List.of(), null);
        assertThat(GarantiaRecomendadas.completar(dos, CATALOGO)).isSameAs(dos);
    }

    @Test
    void siTodasEstanRestringidasRecomiendaLaMasSuaveConCuidado() {
        List<Motivo> todas = CATALOGO.stream().map(rutina -> new Motivo(rutina.codigo(), "No.")).toList();
        Recomendacion completa = GarantiaRecomendadas.completar(analisis(List.of(), todas, null), CATALOGO);
        assertThat(completa.recomendadas()).containsExactly(new Motivo("estira", GarantiaRecomendadas.MOTIVO_CUIDADO));
        assertThat(completa.restringidas()).extracting(Motivo::rutina).doesNotContain("estira").hasSize(4);
    }

    @Test
    void sinCatalogoOSinAnalisisNoInventaNada() {
        Recomendacion vacia = analisis(List.of(), List.of(), null);
        assertThat(GarantiaRecomendadas.completar(vacia, List.of())).isSameAs(vacia);
        assertThat(GarantiaRecomendadas.completar(null, CATALOGO)).isNull();
    }

    private static Recomendacion analisis(List<Motivo> recomendadas, List<Motivo> restringidas, String objetivo) {
        return new Recomendacion("Resumen.", List.of(), recomendadas, restringidas, List.of("pdf"), objetivo,
                Instant.parse("2026-12-03T15:00:00Z"));
    }

    private static RutinaCatalogo rutina(String codigo, String objetivo, String nivel, int minutos) {
        return new RutinaCatalogo(codigo, codigo, "", objetivo, nivel, minutos, "", "", List.of());
    }
}
