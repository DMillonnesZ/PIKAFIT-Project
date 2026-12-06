package com.pikafit.usuario.comunicado.infrastructure.persistence.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import com.pikafit.usuario.comunicado.domain.repository.LecturaRepository;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

/**
 * Adaptador: hasta cuándo vio cada socio sus comunicados, en "lecturas_comunicados" (una por socio, índice único
 * por socio_id). Campos: socio_id y vistos_hasta. Es de la app: el panel no la usa.
 */
@Component
class LecturaRepositoryMongo implements LecturaRepository {

    static final String COLECCION = "lecturas_comunicados";

    private final MongoTemplate mongo;

    LecturaRepositoryMongo(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @EventListener(ApplicationReadyEvent.class)
    void crearIndices() {
        mongo.indexOps(COLECCION).createIndex(new Index().on("socio_id", Sort.Direction.ASC).unique()
                .named("socio_unico"));
    }

    @Override
    public Optional<Instant> vistosHasta(String socioId) {
        if (!ObjectId.isValid(socioId)) {
            return Optional.empty();
        }
        Document lectura = mongo.getCollection(COLECCION).find(Filters.eq("socio_id", new ObjectId(socioId))).first();
        return Optional.ofNullable(lectura).map(documento -> documento.getDate("vistos_hasta").toInstant());
    }

    @Override
    public void marcarVistos(String socioId, Instant momento) {
        if (!ObjectId.isValid(socioId)) {
            return;
        }
        mongo.getCollection(COLECCION).updateOne(Filters.eq("socio_id", new ObjectId(socioId)),
                Updates.set("vistos_hasta", Date.from(momento)), new UpdateOptions().upsert(true));
    }
}
