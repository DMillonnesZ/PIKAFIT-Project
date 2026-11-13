package com.pikafit.usuario.clinica.domain;

import java.util.List;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.repository.Repository;

/** Solo lectura: no hereda save ni delete, así la app no puede modificar las clínicas del panel. */
public interface ClinicaRepository extends Repository<Clinica, ObjectId> {

    /** Las que el socio puede ver: activas y no eliminadas. */
    List<Clinica> findByActivaTrueAndEliminadaFalse();

    Optional<Clinica> findByCodigoAndActivaTrueAndEliminadaFalse(String codigo);
}
