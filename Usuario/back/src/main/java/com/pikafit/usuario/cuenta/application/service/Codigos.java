package com.pikafit.usuario.cuenta.application.service;

import java.security.SecureRandom;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Genera códigos de 6 dígitos al azar (seguro) y guarda solo su hash. */
@Component
public class Codigos {

    private final SecureRandom azar = new SecureRandom();
    private final PasswordEncoder hash;

    Codigos(PasswordEncoder hash) {
        this.hash = hash;
    }

    String generar() {
        return String.format("%06d", azar.nextInt(1_000_000));
    }

    String hash(String codigo) {
        return hash.encode(codigo);
    }

    boolean coincide(String codigo, String hashGuardado) {
        return codigo != null && codigo.matches("\\d{6}") && hash.matches(codigo, hashGuardado);
    }
}
