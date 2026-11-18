package com.pikafit.usuario.shared.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Tokens al azar para los QR (pase del socio, atención en la clínica). En la base solo se guarda su SHA-256 en
 * hexadecimal: quien lea la base no puede armar un QR válido. El panel calcula el mismo hash al leer el QR.
 */
public final class Tokens {

    private static final SecureRandom AZAR = new SecureRandom();

    private Tokens() {
    }

    /** 32 bytes al azar en Base64 URL sin relleno (43 caracteres). */
    public static String nuevo() {
        byte[] bytes = new byte[32];
        AZAR.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String sha256(String token) {
        try {
            byte[] resumen = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resumen);
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 no disponible", error);
        }
    }
}
