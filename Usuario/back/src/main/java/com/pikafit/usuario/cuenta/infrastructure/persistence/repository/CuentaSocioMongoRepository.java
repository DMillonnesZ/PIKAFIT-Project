package com.pikafit.usuario.cuenta.infrastructure.persistence.repository;

import com.pikafit.usuario.cuenta.infrastructure.persistence.document.CuentaSocioDocument;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.repository.Repository;

/** Spring Data de "cuentas_socio" (colección de la app). Sin delete: una cuenta no se borra desde la app. */
interface CuentaSocioMongoRepository extends Repository<CuentaSocioDocument, ObjectId> {

    Optional<CuentaSocioDocument> findById(ObjectId id);

    Optional<CuentaSocioDocument> findBySocioId(ObjectId socioId);

    Optional<CuentaSocioDocument> findByGoogleSub(String googleSub);

    CuentaSocioDocument save(CuentaSocioDocument cuenta);
}
