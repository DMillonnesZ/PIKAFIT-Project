package com.pikafit.usuario.cuenta.domain;

import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface SesionSocioRepository extends MongoRepository<SesionSocio, ObjectId> {

    Optional<SesionSocio> findByTokenHash(String tokenHash);
}
