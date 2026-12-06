package com.pikafit.usuario.socio.infrastructure.persistence.repository;

import com.pikafit.usuario.socio.infrastructure.persistence.document.SocioDocument;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.repository.Repository;

/** Spring Data sin save ni delete: el socio lo crea y borra el panel; la app solo actualiza su perfil. */
interface SocioMongoRepository extends Repository<SocioDocument, ObjectId> {

    Optional<SocioDocument> findById(ObjectId id);

    Optional<SocioDocument> findByCorreo(String correo);
}
