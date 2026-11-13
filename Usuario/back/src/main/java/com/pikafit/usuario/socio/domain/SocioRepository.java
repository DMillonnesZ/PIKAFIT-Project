package com.pikafit.usuario.socio.domain;

import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.repository.Repository;

/** Solo lectura: no hereda save ni delete. El perfil se actualiza campo por campo en PerfilService. */
public interface SocioRepository extends Repository<Socio, ObjectId> {

    Optional<Socio> findById(ObjectId id);

    Optional<Socio> findByCorreo(String correo);
}
