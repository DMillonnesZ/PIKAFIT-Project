package com.pikafit.usuario.sede.domain;

import java.util.List;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.repository.Repository;

/** Solo lectura: no hereda save ni delete, así la app no puede modificar las sedes del panel. */
public interface SedeRepository extends Repository<Sede, ObjectId> {

    Optional<Sede> findByIdAndEliminadaFalse(ObjectId id);

    /** Las que ve el socio: activas y no eliminadas. */
    List<Sede> findByActivaTrueAndEliminadaFalse();
}
