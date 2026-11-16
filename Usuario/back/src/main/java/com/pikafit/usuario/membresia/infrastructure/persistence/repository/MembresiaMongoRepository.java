package com.pikafit.usuario.membresia.infrastructure.persistence.repository;

import com.pikafit.usuario.membresia.infrastructure.persistence.document.MembresiaDocument;
import java.util.List;
import org.bson.types.ObjectId;
import org.springframework.data.repository.Repository;

/** Spring Data de solo lectura: la app no modifica las membresías del panel. */
interface MembresiaMongoRepository extends Repository<MembresiaDocument, ObjectId> {

    List<MembresiaDocument> findBySocioIdOrderByFechaInicioDesc(ObjectId socioId);
}
