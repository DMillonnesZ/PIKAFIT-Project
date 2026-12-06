package com.pikafit.usuario.socio.domain.service;

import java.util.regex.Pattern;

/** Misma regla que el panel para el teléfono, así un dato válido en un lado lo es en el otro. */
public final class ReglasPerfil {

    private static final Pattern TELEFONO = Pattern.compile("^\\d{9}$");

    private ReglasPerfil() {
    }

    /** Quita espacios, guiones, paréntesis y el +51: "+51 987 654-321" → "987654321". */
    public static String limpiarTelefono(String texto) {
        return texto == null ? null : texto.replaceAll("[\\s\\-()]", "").replaceFirst("^\\+51", "");
    }

    public static boolean telefonoValido(String telefono) {
        return telefono.isEmpty() || TELEFONO.matcher(telefono).matches();
    }
}
