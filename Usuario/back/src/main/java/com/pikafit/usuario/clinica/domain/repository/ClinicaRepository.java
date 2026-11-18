package com.pikafit.usuario.clinica.domain.repository;

import com.pikafit.usuario.clinica.domain.model.Clinica;
import java.util.List;
import java.util.Optional;

/** Puerto: las clínicas que el socio puede ver (activas y no eliminadas), sin saber dónde están guardadas. */
public interface ClinicaRepository {

    List<Clinica> disponibles();

    Optional<Clinica> disponiblePorCodigo(String codigo);

    /** Por su _id aunque ya no esté disponible (para mostrar el nombre en una atención pasada). */
    Optional<Clinica> porId(String id);
}
