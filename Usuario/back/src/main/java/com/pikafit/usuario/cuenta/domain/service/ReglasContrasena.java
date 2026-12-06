package com.pikafit.usuario.cuenta.domain.service;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Mismas reglas que el panel (validadores de Django): mínimo 8 caracteres, no solo números, no una contraseña
 * común y que no se parezca a los datos del socio.
 */
public final class ReglasContrasena {

    public static final int MINIMO = 8;
    public static final int MAXIMO = 128;
    private static final Set<String> COMUNES = Set.of(
            "12345678", "123456789", "1234567890", "password", "password1", "contrasena", "contraseña",
            "qwertyui", "qwerty123", "abcd1234", "abc12345", "11111111", "00000000", "iloveyou", "pikafit123",
            "admin123", "gimnasio", "gimnasio1", "12341234", "asdfghjk", "peru1234", "lima1234", "superman",
            "football", "baseball", "sunshine", "princess", "dragon12", "welcome1", "monkey12");

    private ReglasContrasena() {
    }

    public static List<String> errores(String contrasena, String... datosPersonales) {
        List<String> errores = new ArrayList<>();
        if (contrasena == null || contrasena.length() < MINIMO) {
            errores.add("La contraseña debe tener al menos " + MINIMO + " caracteres.");
            return errores;
        }
        if (contrasena.length() > MAXIMO) {
            errores.add("La contraseña puede tener como máximo " + MAXIMO + " caracteres.");
        }
        if (contrasena.chars().allMatch(Character::isDigit)) {
            errores.add("La contraseña no puede tener solo números.");
        }
        if (COMUNES.contains(contrasena.toLowerCase(Locale.ROOT))) {
            errores.add("Esa contraseña es muy común. Elige otra más difícil de adivinar.");
        }
        if (pareceDatoPersonal(contrasena, datosPersonales)) {
            errores.add("La contraseña se parece demasiado a tus datos personales.");
        }
        return errores;
    }

    private static boolean pareceDatoPersonal(String contrasena, String... datos) {
        String clave = normalizar(contrasena);
        return Stream.of(datos)
                .filter(dato -> dato != null && !dato.isBlank())
                .flatMap(dato -> Stream.of(normalizar(dato).split("[\\s@._-]+")))
                .filter(parte -> parte.length() >= 4)
                .anyMatch(clave::contains);
    }

    private static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFKD).replaceAll("[^\\p{ASCII}]", "")
                .toLowerCase(Locale.ROOT);
    }
}
