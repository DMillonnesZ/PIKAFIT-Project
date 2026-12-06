package com.pikafit.usuario.membresia.api;

import java.util.Optional;

/** Fachada pública de Membresía. */
public interface MembresiaConsulta {

    Optional<MembresiaActual> actual(String socioId);
}
