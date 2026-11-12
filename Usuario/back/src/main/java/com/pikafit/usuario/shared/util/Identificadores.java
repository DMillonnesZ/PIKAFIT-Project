package com.pikafit.usuario.shared.util;

import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Identificadores públicos con el mismo formato que el panel: "slug-codigo" (por ejemplo
 * "pikafit-miraflores-9pakwkgwc2asnbr"). El _id interno de Mongo nunca sale de la API.
 */
public final class Identificadores {

    private static final Pattern CODIGO = Pattern.compile("^[0-9abcdefghjkmnpqrstvwxyz]{15}$");
    private static final Pattern NO_PERMITIDOS = Pattern.compile("[^\\w\\s-]");
    private static final Pattern SEPARADORES = Pattern.compile("[-\\s]+");
    private static final String ALFABETO = "0123456789abcdefghjkmnpqrstvwxyz";
    private static final SecureRandom AZAR = new SecureRandom();

    private Identificadores() {
    }

    /** Código público nuevo de 15 caracteres, con el mismo alfabeto que el panel (core/identificadores.py). */
    public static String nuevoCodigo() {
        StringBuilder codigo = new StringBuilder(15);
        for (int i = 0; i < 15; i++) {
            codigo.append(ALFABETO.charAt(AZAR.nextInt(ALFABETO.length())));
        }
        return codigo.toString();
    }

    /** Slug de las partes (como slugify de Django) más el código fijo. */
    public static String armar(String codigo, String... partes) {
        String slug = slug(partes);
        return slug.isEmpty() ? codigo : slug + "-" + codigo;
    }

    /** Toma el código del final de un identificador; vacío si no tiene el formato. */
    public static Optional<String> extraerCodigo(String identificador) {
        if (identificador == null || identificador.isBlank()) {
            return Optional.empty();
        }
        String texto = identificador.strip().toLowerCase(Locale.ROOT);
        String codigo = texto.substring(texto.lastIndexOf('-') + 1);
        return CODIGO.matcher(codigo).matches() ? Optional.of(codigo) : Optional.empty();
    }

    /** Primera palabra de un texto (el panel arma el slug del socio con el primer nombre y el primer apellido). */
    public static String primeraPalabra(String texto) {
        if (texto == null || texto.isBlank()) {
            return "";
        }
        return texto.strip().split("\\s+")[0];
    }

    static String slug(String... partes) {
        String unido = Arrays.stream(partes).filter(Objects::nonNull).filter(parte -> !parte.isBlank())
                .collect(Collectors.joining(" "));
        String sinTildes = Normalizer.normalize(unido, Normalizer.Form.NFKD).replaceAll("[^\\p{ASCII}]", "");
        String limpio = NO_PERMITIDOS.matcher(sinTildes.toLowerCase(Locale.ROOT)).replaceAll("").strip();
        return SEPARADORES.matcher(limpio).replaceAll("-").replaceAll("^[-_]+|[-_]+$", "");
    }
}
