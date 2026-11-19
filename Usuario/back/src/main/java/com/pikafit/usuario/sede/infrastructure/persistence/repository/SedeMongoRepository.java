package com.pikafit.usuario.sede.infrastructure.persistence.repository;

import com.pikafit.usuario.sede.infrastructure.persistence.document.SedeDocument;
import java.util.List;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.repository.Repository;

/** Spring Data de solo lectura: no hereda save ni delete, así la app no puede modificar las sedes del panel. */
interface SedeMongoRepository extends Repository<SedeDocument, ObjectId> {

    Optional<SedeDocument> findByIdAndEliminadaFalse(ObjectId id);

    List<SedeDocument> findByActivaTrueAndEliminadaFalse();
}
