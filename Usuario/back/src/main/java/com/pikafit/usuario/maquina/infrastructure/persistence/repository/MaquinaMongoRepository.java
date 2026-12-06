package com.pikafit.usuario.maquina.infrastructure.persistence.repository;

import com.pikafit.usuario.maquina.infrastructure.persistence.document.MaquinaDocument;
import java.util.List;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.repository.Repository;

/** Spring Data de solo lectura: la app no modifica las máquinas del panel. */
interface MaquinaMongoRepository extends Repository<MaquinaDocument, ObjectId> {

    List<MaquinaDocument> findBySedeIdAndEstadoAndEliminadaFalse(ObjectId sedeId, String estado);

    Optional<MaquinaDocument> findByQrToken(String qrToken);
}
