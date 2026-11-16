package com.pikafit.usuario.socio.infrastructure.persistence.repository;

import com.pikafit.usuario.socio.domain.model.Socio;
import com.pikafit.usuario.socio.domain.repository.SocioRepository;
import com.pikafit.usuario.socio.infrastructure.persistence.document.SocioDocument;
import com.pikafit.usuario.socio.infrastructure.persistence.mapper.SocioDocumentMapper;
import java.time.Instant;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

/**
 * Adaptador: cumple el puerto SocioRepository sobre la colección "socios" de MongoDB. Al actualizar el perfil usa
 * $set solo en los campos que cambian: nunca reescribe el documento del panel.
 */
@Component
class SocioRepositoryAdapter implements SocioRepository {

    private final SocioMongoRepository socios;
    private final MongoTemplate mongo;

    SocioRepositoryAdapter(SocioMongoRepository socios, MongoTemplate mongo) {
        this.socios = socios;
        this.mongo = mongo;
    }

    @Override
    public Optional<Socio> porId(String id) {
        return id == null || !ObjectId.isValid(id) ? Optional.empty()
                : socios.findById(new ObjectId(id)).map(SocioDocumentMapper::aDominio);
    }

    @Override
    public Optional<Socio> porCorreo(String correo) {
        return socios.findByCorreo(correo).map(SocioDocumentMapper::aDominio);
    }

    @Override
    public void actualizarPerfil(String id, String nombres, String apellidos, String telefono, Instant ahora) {
        Update cambios = new Update();
        if (nombres != null) {
            cambios.set("nombres", nombres);
        }
        if (apellidos != null) {
            cambios.set("apellidos", apellidos);
        }
        if (telefono != null) {
            cambios.set("telefono", telefono);
        }
        if (cambios.getUpdateObject().isEmpty() || !ObjectId.isValid(id)) {
            return;
        }
        cambios.set("fecha_actualizacion", ahora);
        mongo.updateFirst(Query.query(Criteria.where("_id").is(new ObjectId(id))), cambios, SocioDocument.class);
    }
}
