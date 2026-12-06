package com.pikafit.usuario.sede.api;

import java.util.Optional;

/** Fachada pública de Sedes. */
public interface SedeConsulta {

    /** La sede vigente (no eliminada) con ese id interno. */
    Optional<SedeResumen> porId(String id);

    /** Dónde está la sede vigente con ese id interno (para buscar clínicas cerca de ella). */
    Optional<UbicacionSede> ubicacion(String id);

    /** Horario de la sede vigente y si atiende en este momento. */
    Optional<HorarioSede> horario(String id);
}
