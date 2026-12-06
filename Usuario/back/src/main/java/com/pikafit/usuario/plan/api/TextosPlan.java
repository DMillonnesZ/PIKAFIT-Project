package com.pikafit.usuario.plan.api;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;

/** Textos de planes y membresías, iguales a planes/textos.py del panel (la app no arma importes ni duraciones). */
public final class TextosPlan {

    public static final String DIAS = "dias";
    private static final Map<Integer, Tipo> TIPOS_EN_MESES = Map.of(
            1, new Tipo("mensual", "Mensual"), 2, new Tipo("bimestral", "Bimestral"),
            3, new Tipo("trimestral", "Trimestral"), 6, new Tipo("semestral", "Semestral"),
            12, new Tipo("anual", "Anual"));

    private TextosPlan() {
    }

    /** 1 día, 15 días, 1 mes, 3 meses, 1 año, 18 meses, 2 años. */
    public static String duracion(int cantidad, String unidad) {
        if (DIAS.equals(unidad)) {
            return cantidad + (cantidad == 1 ? " día" : " días");
        }
        if (cantidad % 12 == 0) {
            int anios = cantidad / 12;
            return anios + (anios == 1 ? " año" : " años");
        }
        return cantidad + (cantidad == 1 ? " mes" : " meses");
    }

    /** Lo que va tras el precio: "día", "mes", "3 meses", "año". */
    public static String periodo(int cantidad, String unidad) {
        if (cantidad == 1) {
            return DIAS.equals(unidad) ? "día" : "mes";
        }
        if (!DIAS.equals(unidad) && cantidad == 12) {
            return "año";
        }
        return duracion(cantidad, unidad);
    }

    public static Tipo tipo(int cantidad, String unidad) {
        if (DIAS.equals(unidad)) {
            return cantidad == 1 ? new Tipo("diario", "Pase diario") : new Tipo("por_dias", "Por días");
        }
        return TIPOS_EN_MESES.getOrDefault(cantidad, new Tipo("por_meses", "Por meses"));
    }

    /** 1234.5 → "S/ 1,234.50" (formato habitual en el Perú). */
    public static String soles(BigDecimal monto) {
        return String.format(Locale.US, "S/ %,.2f", monto == null ? BigDecimal.ZERO : monto);
    }

    /** Días aproximados, solo para ordenar planes de más corto a más largo. */
    public static int diasAproximados(int cantidad, String unidad) {
        return DIAS.equals(unidad) ? cantidad : cantidad * 30;
    }

    public record Tipo(String codigo, String texto) {
    }
}
