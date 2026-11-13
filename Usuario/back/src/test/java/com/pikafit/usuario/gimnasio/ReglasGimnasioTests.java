package com.pikafit.usuario.gimnasio;

import static org.assertj.core.api.Assertions.assertThat;

import com.pikafit.usuario.membresia.api.EstadoMembresia;
import com.pikafit.usuario.plan.api.TextosPlan;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Reglas puras, iguales a las del panel (socios/estados.py y planes/textos.py). */
class ReglasGimnasioTests {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 25);

    @Test
    void estadoDeLaMembresia() {
        assertThat(EstadoMembresia.de(HOY.minusDays(10), HOY.plusDays(8), HOY, 7)).isEqualTo(EstadoMembresia.VIGENTE);
        assertThat(EstadoMembresia.de(HOY.minusDays(10), HOY.plusDays(7), HOY, 7)).isEqualTo(EstadoMembresia.POR_VENCER);
        assertThat(EstadoMembresia.de(HOY.minusDays(10), HOY, HOY, 7)).isEqualTo(EstadoMembresia.POR_VENCER);
        assertThat(EstadoMembresia.de(HOY.minusDays(10), HOY.minusDays(1), HOY, 7)).isEqualTo(EstadoMembresia.VENCIDA);
        assertThat(EstadoMembresia.de(HOY.plusDays(1), HOY.plusDays(30), HOY, 7)).isEqualTo(EstadoMembresia.POR_INICIAR);
        assertThat(EstadoMembresia.VENCIDA.habilitada()).isFalse();
        assertThat(EstadoMembresia.POR_VENCER.habilitada()).isTrue();
    }

    @Test
    void textosDeLosPlanes() {
        assertThat(TextosPlan.duracion(1, "dias")).isEqualTo("1 día");
        assertThat(TextosPlan.duracion(15, "dias")).isEqualTo("15 días");
        assertThat(TextosPlan.duracion(3, "meses")).isEqualTo("3 meses");
        assertThat(TextosPlan.duracion(24, "meses")).isEqualTo("2 años");
        assertThat(TextosPlan.periodo(3, "meses")).isEqualTo("3 meses");
        assertThat(TextosPlan.periodo(12, "meses")).isEqualTo("año");
        assertThat(TextosPlan.tipo(6, "meses").texto()).isEqualTo("Semestral");
        assertThat(TextosPlan.tipo(18, "meses").texto()).isEqualTo("Por meses");
        assertThat(TextosPlan.tipo(15, "dias").texto()).isEqualTo("Por días");
        assertThat(TextosPlan.soles(new BigDecimal("1234.5"))).isEqualTo("S/ 1,234.50");
    }
}
