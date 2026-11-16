package com.pikafit.usuario.cuenta.infrastructure.persistence.repository;

import com.pikafit.usuario.cuenta.infrastructure.persistence.document.SesionSocioDocument;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.repository.Repository;

/** Spring Data de "sesiones_socio" (colección de la app). */
interface SesionSocioMongoRepository extends Repository<SesionSocioDocument, ObjectId> {

    Optional<SesionSocioDocument> findByTokenHash(String tokenHash);

    SesionSocioDocument save(SesionSocioDocument sesion);
}
