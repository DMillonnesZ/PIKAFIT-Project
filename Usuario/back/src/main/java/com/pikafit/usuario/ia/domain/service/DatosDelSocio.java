package com.pikafit.usuario.ia.domain.service;

import com.pikafit.usuario.ia.domain.model.RutinaCatalogo;
import com.pikafit.usuario.socio.api.FichaSocio;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Lo que el socio contó en su perfil, en texto para la IA (edad, peso, altura, IMC, objetivo y alergias). */
public final class DatosDelSocio {

    private DatosDelSocio() {
    }

    /** Una línea por dato; vacío si no completó nada. */
    public static String texto(FichaSocio ficha, LocalDate hoy) {
        if (ficha == null) {
            return "";
        }
        List<String> datos = new ArrayList<>();
        if (ficha.fechaNacimiento() != null) {
            datos.add("Edad: " + Period.between(ficha.fechaNacimiento(), hoy).getYears() + " años.");
        }
        if (ficha.pesoKg() != null) {
            datos.add("Peso: " + String.format(Locale.ROOT, "%.1f", ficha.pesoKg()) + " kg.");
        }
        if (ficha.alturaCm() != null) {
            datos.add("Altura: " + ficha.alturaCm() + " cm.");
        }
        if (ficha.pesoKg() != null && ficha.alturaCm() != null) {
            double metros = ficha.alturaCm() / 100.0;
            datos.add("IMC: " + String.format(Locale.ROOT, "%.1f", ficha.pesoKg() / (metros * metros)) + ".");
        }
        if (ficha.objetivo() != null) {
            datos.add("Su objetivo principal: " + RutinaCatalogo.objetivoTexto(ficha.objetivo()) + ".");
        }
        if (ficha.alergias() != null) {
            datos.add("Alergias o restricciones (nunca las incluyas): " + ficha.alergias());
        }
        return datos.isEmpty() ? "" : "Lo que contó en su perfil:\n- " + String.join("\n- ", datos) + "\n";
    }
}
