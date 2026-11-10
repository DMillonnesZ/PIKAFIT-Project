package com.pikafit.usuario.sede.api;

import java.util.Optional;

/** Fachada pública de Sedes. */
public interface SedeConsulta {

    /** La sede vigente (no eliminada) con ese id interno. */
    Optional<SedeResumen> porId(String id);
}
