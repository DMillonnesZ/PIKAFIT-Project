package com.pikafit.usuario.resultado.domain.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;

/** Qué se acepta como resultado médico: solo PDF de verdad (no basta con la extensión) y nombres limpios. */
public final class ReglasArchivo {

    /** Archivos por envío y archivos guardados por socio. */
    public static final int MAXIMO_POR_ENVIO = 5;
    public static final int MAXIMO_GUARDADOS = 10;
    private static final int LARGO_NOMBRE = 120;
    private static final byte[] FIRMA_PDF = "%PDF-".getBytes(StandardCharsets.US_ASCII);

    private ReglasArchivo() {
    }

    /** Todo PDF empieza con "%PDF-". Así se rechaza una imagen o un .exe renombrado a .pdf. */
    public static boolean esPdf(InputStream contenido) throws IOException {
        byte[] inicio = contenido.readNBytes(FIRMA_PDF.length);
        return Arrays.equals(inicio, FIRMA_PDF);
    }

    /** Nombre que se guarda y se muestra: sin carpetas ni caracteres de control, con extensión .pdf. */
    public static String nombreLimpio(String original) {
        String nombre = original == null ? "" : original;
        nombre = nombre.substring(Math.max(nombre.lastIndexOf('/'), nombre.lastIndexOf('\\')) + 1);
        nombre = nombre.replaceAll("[\\p{Cntrl}\"<>|:*?]", "").strip();
        if (nombre.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            nombre = nombre.substring(0, nombre.length() - 4).strip();
        }
        if (nombre.isEmpty()) {
            nombre = "resultados";
        }
        if (nombre.length() > LARGO_NOMBRE - 4) {
            nombre = nombre.substring(0, LARGO_NOMBRE - 4).strip();
        }
        return nombre + ".pdf";
    }

    /** "850 KB", "1.2 MB". */
    public static String tamanoTexto(long bytes) {
        if (bytes < 1024 * 1024) {
            return Math.max(1, Math.round(bytes / 1024.0)) + " KB";
        }
        return String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0));
    }
}
