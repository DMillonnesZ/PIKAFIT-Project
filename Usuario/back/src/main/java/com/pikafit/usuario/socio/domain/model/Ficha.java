package com.pikafit.usuario.socio.domain.model;

import java.time.LocalDate;

/**
 * Los datos que el socio completa en su perfil (no los maneja el panel): nacimiento, peso, altura, objetivo,
 * alergias y su foto. Cualquiera puede faltar (null).
 *
 * @param fotoTipo image/jpeg, image/png o image/webp
 */
public record Ficha(LocalDate fechaNacimiento, Double pesoKg, Integer alturaCm, String objetivo, String alergias,
                    String fotoTipo, byte[] foto) {

    public static final Ficha VACIA = new Ficha(null, null, null, null, null, null, null);

    public Ficha conDatos(LocalDate fechaNacimiento, Double pesoKg, Integer alturaCm, String objetivo,
                          String alergias) {
        return new Ficha(fechaNacimiento, pesoKg, alturaCm, objetivo, alergias, fotoTipo, foto);
    }

    public Ficha conFoto(String tipo, byte[] contenido) {
        return new Ficha(fechaNacimiento, pesoKg, alturaCm, objetivo, alergias, tipo, contenido);
    }
}
