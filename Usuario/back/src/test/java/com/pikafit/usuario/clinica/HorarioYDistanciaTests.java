package com.pikafit.usuario.clinica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.pikafit.usuario.clinica.domain.model.Coordenadas;
import com.pikafit.usuario.clinica.domain.model.DiaHorario;
import com.pikafit.usuario.clinica.domain.service.Horario;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Reglas puras (sin base ni Spring): mismo resumen de horario que el panel, apertura y distancias. */
class HorarioYDistanciaTests {

    private static final List<DiaHorario> HORARIO = List.of(
            new DiaHorario("lunes", true, "08:00", "18:00"),
            new DiaHorario("martes", true, "08:00", "18:00"),
            new DiaHorario("miercoles", true, "08:00", "18:00"),
            new DiaHorario("jueves", true, "08:00", "18:00"),
            new DiaHorario("viernes", true, "09:00", "17:00"),
            new DiaHorario("sabado", true, "08:00", "13:00"),
            new DiaHorario("domingo", false, "", ""));

    @Test
    void resumeLosDiasSeguidosConElMismoHorario() {
        assertThat(Horario.resumen(HORARIO))
                .isEqualTo("Lun – Jue 08:00–18:00 · Vie 09:00–17:00 · Sáb 08:00–13:00");
        assertThat(Horario.resumen(List.of())).isEqualTo("Sin horario");
    }

    @Test
    void sabeSiEstaAbiertaAhora() {
        LocalDateTime lunes = LocalDateTime.of(2026, 11, 23, 10, 0);  // lunes 23 de noviembre de 2026
        assertThat(Horario.abierta(HORARIO, lunes)).isTrue();
        assertThat(Horario.abierta(HORARIO, lunes.withHour(18))).isFalse();  // cierra a las 18:00
        assertThat(Horario.abierta(HORARIO, lunes.withHour(7).withMinute(59))).isFalse();
        assertThat(Horario.abierta(HORARIO, lunes.plusDays(6))).isFalse();  // domingo cerrado
        assertThat(Horario.abierta(List.of(new DiaHorario("lunes", true, "8am", "6pm")), lunes)).isFalse();
    }

    @Test
    void midaLaDistanciaEnLineaRecta() {
        Coordenadas kennedy = new Coordenadas(-12.1211, -77.0297);
        assertThat(kennedy.distanciaKm(new Coordenadas(-12.0970, -77.0360))).isCloseTo(2.766, within(0.001));
        assertThat(kennedy.distanciaKm(kennedy)).isZero();
    }

    @Test
    void muestraMetrosOKilometros() {
        assertThat(Coordenadas.texto(0.2542)).isEqualTo("250 m");
        assertThat(Coordenadas.texto(0.001)).isEqualTo("10 m");
        assertThat(Coordenadas.texto(2.766)).isEqualTo("2.8 km");
        assertThat(Coordenadas.texto(12.024)).isEqualTo("12.0 km");
    }
}
