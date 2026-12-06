package com.pikafit.usuario.ia.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pikafit.usuario.ia.domain.model.Recomendacion;
import com.pikafit.usuario.ia.domain.model.RutinaCatalogo;
import com.pikafit.usuario.shared.exception.ServicioNoDisponibleException;
import com.pikafit.usuario.socio.api.FichaSocio;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** El pedido a la IA y cómo se filtra su respuesta: solo rutinas del catálogo, máximo 3 y gana la restricción. */
class PromptRecomendacionTests {

    private static final Instant AHORA = Instant.parse("2026-12-02T15:00:00Z");
    private static final List<RutinaCatalogo> CATALOGO = List.of(
            rutina("a", "Cardio suave", "bajo"), rutina("b", "HIIT", "alto"), rutina("c", "Yoga", "bajo"),
            rutina("d", "Core", "moderado"), rutina("e", "Pilates", "bajo"));

    @Test
    void leeLosDatosDelSocioQueTraenSusResultados() {
        FichaSocio datos = PromptRecomendacion.datos("{\"resumen\": \"x\", \"datos\": {\"peso_kg\": 68.4, "
                + "\"altura_cm\": 167.6, \"fecha_nacimiento\": \"1998-04-12\", \"alergias\": \" Penicilina \"}}");
        assertThat(datos).isEqualTo(new FichaSocio(LocalDate.of(1998, 4, 12), 68.4, 168, null, "Penicilina"));

        // Lo que no viene o no se entiende queda vacío para que lo llene él
        assertThat(PromptRecomendacion.datos("{\"datos\": {\"peso_kg\": null, \"fecha_nacimiento\": \"12/04/98\", "
                + "\"alergias\": \"\"}}")).isEqualTo(new FichaSocio(null, null, null, null, null));
        assertThat(PromptRecomendacion.datos("{\"resumen\": \"x\"}")).isEqualTo(new FichaSocio(null, null, null, null,
                null));
        assertThat(PromptRecomendacion.datos("sin json")).isEqualTo(new FichaSocio(null, null, null, null, null));
    }

    @Test
    void elPedidoLlevaElObjetivoYCadaRutinaConSusEjercicios() {
        String pedido = PromptRecomendacion.pedido(CATALOGO, "rehabilitacion", "");
        assertThat(pedido).startsWith("Objetivo del socio: Rehabilitación.")
                .contains("- codigo: b | HIIT | objetivo: Movilidad | nivel: Principiante | 30 min")
                .contains("Ejercicio (Máquina, Cardio; Piernas; impacto alto; 3x12)");
        assertThat(PromptRecomendacion.pedido(List.of(), null, "")).contains("no lo indicó", "aún no tiene rutinas");
    }

    @Test
    void filtraLaRespuesta() {
        String respuesta = """
                Aquí está: {"resumen": "  Todo   en orden. ", "cuidados": ["Hidrátate", 7, ""],
                "recomendadas": [{"codigo": "a", "motivo": "Suave."}, {"codigo": "b", "motivo": "x"},
                {"codigo": "zz", "motivo": "x"}, {"codigo": "a", "motivo": "repetida"}, {"codigo": "c"},
                {"codigo": "d", "motivo": "x"}, {"codigo": "e", "motivo": "x"}],
                "restringidas": [{"codigo": "b", "motivo": "Mucho impacto."}]}""";
        Recomendacion leida = PromptRecomendacion.leer(respuesta, CATALOGO, List.of("pdf1"), null, AHORA);
        assertThat(leida.resumen()).isEqualTo("Todo en orden.");
        assertThat(leida.cuidados()).containsExactly("Hidrátate");
        assertThat(leida.recomendadas()).extracting(Recomendacion.Motivo::rutina).containsExactly("a", "c", "d");
        assertThat(leida.recomendadas().get(1).motivo()).isEmpty();
        assertThat(leida.restringidas()).extracting(Recomendacion.Motivo::rutina).containsExactly("b");
        assertThat(leida.resultados()).containsExactly("pdf1");
        assertThat(leida.generadaEn()).isEqualTo(AHORA);
    }

    @Test
    void sinElJsonPedidoFalla() {
        assertThatThrownBy(() -> PromptRecomendacion.leer("No sé.", CATALOGO, List.of(), null, AHORA))
                .isInstanceOf(ServicioNoDisponibleException.class);
        assertThatThrownBy(() -> PromptRecomendacion.leer("{\"cuidados\": []}", CATALOGO, List.of(), null, AHORA))
                .isInstanceOf(ServicioNoDisponibleException.class);
        assertThatThrownBy(() -> PromptRecomendacion.leer("{roto", CATALOGO, List.of(), null, AHORA))
                .isInstanceOf(ServicioNoDisponibleException.class);
    }

    private static RutinaCatalogo rutina(String codigo, String nombre, String impacto) {
        return new RutinaCatalogo(codigo, nombre, "", "movilidad", "principiante", 30, "", "",
                List.of(new RutinaCatalogo.Ejercicio("Ejercicio", "Máquina", "Cardio", List.of("Piernas"), impacto, 3,
                        "12", 60, "", "", "")));
    }
}
