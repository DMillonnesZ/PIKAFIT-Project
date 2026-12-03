package com.pikafit.usuario.socio.domain.service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.Period;
import java.util.Arrays;
import java.util.Set;

/** Límites de lo que el socio completa en su perfil y los cálculos que se muestran (edad e IMC). */
public final class ReglasFicha {

    public static final Set<String> OBJETIVOS = Set.of("perdida_grasa", "hipertrofia", "movilidad", "rehabilitacion",
            "fuerza");
    public static final double PESO_MINIMO = 25;
    public static final double PESO_MAXIMO = 300;
    public static final int ALTURA_MINIMA = 100;
    public static final int ALTURA_MAXIMA = 250;
    public static final int EDAD_MINIMA = 12;
    public static final int EDAD_MAXIMA = 100;
    public static final int LARGO_ALERGIAS = 300;
    /** La app reduce la foto antes de subirla; esto es el tope. */
    public static final int MAXIMO_BYTES_FOTO = 1024 * 1024;

    private ReglasFicha() {
    }

    public static int edad(LocalDate nacimiento, LocalDate hoy) {
        return Period.between(nacimiento, hoy).getYears();
    }

    /** Índice de masa corporal con un decimal; null si falta el peso o la altura. */
    public static Double imc(Double pesoKg, Integer alturaCm) {
        if (pesoKg == null || alturaCm == null || alturaCm == 0) {
            return null;
        }
        double metros = alturaCm / 100.0;
        return Math.round(pesoKg / (metros * metros) * 10) / 10.0;
    }

    /** Quita espacios de más; vacío queda como null (sin dato). */
    public static String limpiarTexto(String texto) {
        if (texto == null) {
            return null;
        }
        String limpio = String.join(" ", texto.strip().split("\\s+"));
        return limpio.isEmpty() ? null : limpio;
    }

    /** image/jpeg, image/png o image/webp según el contenido; null si no es una foto de esas. */
    public static String tipoFoto(byte[] contenido) {
        if (empieza(contenido, 0, new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF})) {
            return "image/jpeg";
        }
        if (empieza(contenido, 0, new byte[] {(byte) 0x89, 'P', 'N', 'G'})) {
            return "image/png";
        }
        if (empieza(contenido, 0, ascii("RIFF")) && empieza(contenido, 8, ascii("WEBP"))) {
            return "image/webp";
        }
        return null;
    }

    private static boolean empieza(byte[] contenido, int desde, byte[] firma) {
        return contenido != null && contenido.length >= desde + firma.length
                && Arrays.equals(Arrays.copyOfRange(contenido, desde, desde + firma.length), firma);
    }

    private static byte[] ascii(String texto) {
        return texto.getBytes(StandardCharsets.US_ASCII);
    }
}
