package com.pikafit.usuario.clinica.infrastructure.persistence.repository;

import com.pikafit.usuario.clinica.infrastructure.persistence.document.ClinicaDocument;
import java.util.List;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.repository.Repository;

/** Spring Data de solo lectura: la app no modifica las clínicas del panel. */
interface ClinicaMongoRepository extends Repository<ClinicaDocument, ObjectId> {

    List<ClinicaDocument> findByActivaTrueAndEliminadaFalse();

    Optional<ClinicaDocument> findByCodigoAndActivaTrueAndEliminadaFalse(String codigo);

    Optional<ClinicaDocument> findById(ObjectId id);
}
