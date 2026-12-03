package com.pikafit.usuario.ia.domain.service;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Lo que el socio puede enviarle al Coach IA: hasta MAXIMO_ADJUNTOS fotos (JPG, PNG o WebP) o PDF de hasta
 * MAXIMO_BYTES_ADJUNTO cada uno, y un audio WAV de hasta MAXIMO_BYTES_AUDIO (un minuto). El tipo se reconoce por el
 * contenido, no por la extensión: un archivo renombrado no pasa.
 */
public final class ReglasAdjuntos {

    public static final int MAXIMO_ADJUNTOS = 3;
    public static final long MAXIMO_BYTES_ADJUNTO = 4L * 1024 * 1024;
    public static final long MAXIMO_BYTES_AUDIO = 2L * 1024 * 1024;
    public static final String AUDIO = "audio/wav";
    private static final int LARGO_NOMBRE = 80;

    private ReglasAdjuntos() {
    }

    /** image/jpeg, image/png, image/webp o application/pdf; null si no es ninguno de ellos. */
    public static String tipo(byte[] contenido) {
        if (empieza(contenido, 0, new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF})) {
            return "image/jpeg";
        }
        if (empieza(contenido, 0, new byte[] {(byte) 0x89, 'P', 'N', 'G'})) {
            return "image/png";
        }
        if (empieza(contenido, 0, ascii("RIFF")) && empieza(contenido, 8, ascii("WEBP"))) {
            return "image/webp";
        }
        if (empieza(contenido, 0, ascii("%PDF-"))) {
            return "application/pdf";
        }
        return null;
    }

    /** Un WAV empieza con "RIFF" y lleva "WAVE" en el byte 8. */
    public static boolean esWav(byte[] contenido) {
        return empieza(contenido, 0, ascii("RIFF")) && empieza(contenido, 8, ascii("WAVE"));
    }

    /** Nombre para mostrar y para la IA: sin carpetas ni caracteres raros. */
    public static String nombreLimpio(String original) {
        String nombre = original == null ? "" : original;
        nombre = nombre.substring(Math.max(nombre.lastIndexOf('/'), nombre.lastIndexOf('\\')) + 1);
        nombre = nombre.replaceAll("[\\p{Cntrl}\"<>|:*?]", "").strip();
        if (nombre.isEmpty()) {
            return "archivo";
        }
        return nombre.length() <= LARGO_NOMBRE ? nombre : nombre.substring(0, LARGO_NOMBRE).strip();
    }

    private static boolean empieza(byte[] contenido, int desde, byte[] firma) {
        return contenido != null && contenido.length >= desde + firma.length
                && Arrays.equals(Arrays.copyOfRange(contenido, desde, desde + firma.length), firma);
    }

    private static byte[] ascii(String texto) {
        return texto.getBytes(StandardCharsets.US_ASCII);
    }
}
