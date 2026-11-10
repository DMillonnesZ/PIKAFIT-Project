package com.pikafit.usuario.cuenta.domain;

import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface CuentaSocioRepository extends MongoRepository<CuentaSocio, ObjectId> {

    Optional<CuentaSocio> findBySocioId(ObjectId socioId);

    Optional<CuentaSocio> findByGoogleSub(String googleSub);
}
