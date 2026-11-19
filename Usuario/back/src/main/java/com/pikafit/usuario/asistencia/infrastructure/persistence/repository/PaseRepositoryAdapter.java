package com.pikafit.usuario.asistencia.infrastructure.persistence.repository;

import com.pikafit.usuario.asistencia.domain.model.PaseSocio;
import com.pikafit.usuario.asistencia.domain.repository.PaseRepository;
import com.pikafit.usuario.asistencia.infrastructure.persistence.document.PaseSocioDocument;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

/** Adaptador: cumple el puerto PaseRepository sobre la colección "pases_socio" de MongoDB. */
@Component
class PaseRepositoryAdapter implements PaseRepository {

    private final MongoTemplate mongo;

    PaseRepositoryAdapter(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public void reemplazar(PaseSocio pase) {
        ObjectId socioId = new ObjectId(pase.socioId());
        mongo.remove(Query.query(Criteria.where("socio_id").is(socioId).and("usado_en").isNull()),
                PaseSocioDocument.class);
        mongo.insert(new PaseSocioDocument(null, socioId, pase.tokenHash(), pase.creadoEn(), pase.expira(), null));
    }
}
