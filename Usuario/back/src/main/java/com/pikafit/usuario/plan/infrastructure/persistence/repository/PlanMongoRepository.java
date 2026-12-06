package com.pikafit.usuario.plan.infrastructure.persistence.repository;

import com.pikafit.usuario.plan.infrastructure.persistence.document.PlanDocument;
import java.util.List;
import org.bson.types.ObjectId;
import org.springframework.data.repository.Repository;

/** Spring Data de solo lectura: la app no modifica los planes del panel. */
interface PlanMongoRepository extends Repository<PlanDocument, ObjectId> {

    List<PlanDocument> findByActivoTrueAndEliminadoFalse();
}
