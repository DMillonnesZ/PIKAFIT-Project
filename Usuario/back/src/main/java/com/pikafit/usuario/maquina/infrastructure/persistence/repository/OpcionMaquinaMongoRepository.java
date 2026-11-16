package com.pikafit.usuario.maquina.infrastructure.persistence.repository;

import com.pikafit.usuario.maquina.infrastructure.persistence.document.OpcionMaquinaDocument;
import java.util.Collection;
import java.util.List;
import org.bson.types.ObjectId;
import org.springframework.data.repository.Repository;

/** Spring Data de solo lectura del catálogo de opciones. */
interface OpcionMaquinaMongoRepository extends Repository<OpcionMaquinaDocument, ObjectId> {

    List<OpcionMaquinaDocument> findByIdIn(Collection<ObjectId> ids);
}
