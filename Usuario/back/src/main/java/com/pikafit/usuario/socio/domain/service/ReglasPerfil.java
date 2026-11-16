package com.pikafit.usuario.socio.domain.service;

import java.util.regex.Pattern;

/** Mismas reglas que el panel para nombres y teléfono, así un dato válido en un lado lo es en el otro. */
public final class ReglasPerfil {

    public static final String PATRON_NOMBRE = "^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ' -]*$";
    public static final int MAXIMO_NOMBRE = 80;
    private static final Pattern TELEFONO = Pattern.compile("^(\\+51)?\\d{6,9}$");

    private ReglasPerfil() {
    }

    /** Quita espacios de más: "  Ana   María " → "Ana María". */
    public static String limpiarNombre(String texto) {
        return texto == null ? null : String.join(" ", texto.strip().split("\\s+"));
    }

    /** Quita espacios, guiones y paréntesis: "987 654-321" → "987654321". */
    public static String limpiarTelefono(String texto) {
        return texto == null ? null : texto.replaceAll("[\\s\\-()]", "");
    }

    public static boolean telefonoValido(String telefono) {
        return telefono.isEmpty() || TELEFONO.matcher(telefono).matches();
    }
}
