package com.pikafit.usuario.sede.domain.repository;

import com.pikafit.usuario.sede.domain.model.Sede;
import java.util.List;
import java.util.Optional;

/** Puerto: lo que el dominio necesita leer de las sedes, sin saber dónde están guardadas. */
public interface SedeRepository {

    /** La sede vigente (no eliminada). Un id mal formado se trata como inexistente. */
    Optional<Sede> porId(String id);

    /** Las que ve el socio: activas y no eliminadas. */
    List<Sede> activas();
}
