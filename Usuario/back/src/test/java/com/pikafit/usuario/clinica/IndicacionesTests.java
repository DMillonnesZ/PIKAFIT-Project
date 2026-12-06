package com.pikafit.usuario.clinica;

import static org.assertj.core.api.Assertions.assertThat;

import com.pikafit.usuario.clinica.domain.model.Indicacion;
import com.pikafit.usuario.clinica.domain.model.Maniobra;
import com.pikafit.usuario.clinica.domain.model.ModoViaje;
import com.pikafit.usuario.clinica.domain.service.Indicaciones;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Textos de las indicaciones paso a paso y de los tiempos. */
class IndicacionesTests {

    private static List<String> textos(ModoViaje modo, Maniobra... maniobras) {
        return Indicaciones.de(List.of(maniobras), modo, "Desde tu ubicación", "Clínica Surco").stream()
                .map(Indicacion::texto).toList();
    }

    @Test
    void ovalosBifurcacionesYVueltas() {
        assertThat(textos(ModoViaje.AUTO,
                new Maniobra("depart", null, "", 100, null, 90),
                new Maniobra("roundabout", "right", "Avenida Benavides", 300, 2, 10),
                new Maniobra("exit roundabout", "right", "Avenida Benavides", 50, null, 10),
                new Maniobra("fork", "slight left", "Panamericana Sur", 900, null, 10),
                new Maniobra("end of road", "sharp right", null, 120, null, 10),
                new Maniobra("continue", "uturn", "Jirón Lima", 40, null, 10),
                new Maniobra("arrive", null, null, 0, null, 0)))
                .containsExactly(
                        "Desde tu ubicación, avanza en dirección este.",
                        "En el óvalo, toma la segunda salida hacia Avenida Benavides.",
                        "Sal del óvalo por Avenida Benavides.",
                        "En la bifurcación, mantente a la izquierda por Panamericana Sur.",
                        "Al final de la vía, gira bruscamente a la derecha.",
                        "Da la vuelta en U por Jirón Lima.",
                        "Llegas a Clínica Surco.");
    }

    @Test
    void losTramosQueSiguenPorLaMismaViaSeJuntan() {
        List<Indicacion> pasos = Indicaciones.de(List.of(
                new Maniobra("depart", null, "Avenida Larco", 200, null, 0),
                new Maniobra("new name", "straight", "Avenida Larco", 300, null, 0),
                new Maniobra("continue", null, null, 100, null, 0),
                new Maniobra("new name", "straight", "Avenida Arequipa", 1000, null, 0),
                new Maniobra("arrive", "right", null, 0, null, 0)), ModoViaje.PIE, "Desde tu sede", "Clínica Lince");
        assertThat(pasos).extracting(Indicacion::texto).containsExactly(
                "Desde tu sede, camina por Avenida Larco en dirección norte.",
                "Continúa por Avenida Arequipa.",
                "Llegas a Clínica Lince, a tu derecha.");
        assertThat(pasos).extracting(Indicacion::distanciaTexto).containsExactly("600 m", "1.0 km", null);
        assertThat(pasos).extracting(Indicacion::icono).containsExactly("salida", "recto", "llegada");
    }

    @Test
    void tiempos() {
        assertThat(Indicaciones.duracionTexto(20)).isEqualTo("1 min");
        assertThat(Indicaciones.duracionTexto(470)).isEqualTo("8 min");
        assertThat(Indicaciones.duracionTexto(3600)).isEqualTo("1 h");
        assertThat(Indicaciones.duracionTexto(5050)).isEqualTo("1 h 25 min");
    }
}
