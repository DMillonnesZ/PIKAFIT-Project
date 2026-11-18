package com.pikafit.usuario.clinica.infrastructure.persistence.repository;

import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import java.util.concurrent.TimeUnit;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

/**
 * Índices de "atenciones_clinica" que las anotaciones no pueden declarar (parciales: solo las pendientes):
 * - una sola pendiente por socio;
 * - TTL: Mongo borra la pendiente al pasar vence_en (fin del día). Las atendidas no se borran.
 * - las pendientes de una clínica (lo que lista la recepción).
 */
@Component
class IndicesAtenciones {

    private static final Logger REGISTRO = LoggerFactory.getLogger(IndicesAtenciones.class);
    private static final Document PENDIENTES = new Document("estado", "pendiente");

    private final MongoTemplate mongo;

    IndicesAtenciones(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @EventListener(ApplicationReadyEvent.class)
    void crear() {
        try {
            var coleccion = mongo.getCollection("atenciones_clinica");
            coleccion.createIndex(Indexes.ascending("socio_id"), new IndexOptions().name("atencion_pendiente_socio")
                    .unique(true).partialFilterExpression(PENDIENTES));
            coleccion.createIndex(Indexes.ascending("vence_en"), new IndexOptions().name("atencion_pendiente_caduca")
                    .expireAfter(0L, TimeUnit.SECONDS).partialFilterExpression(PENDIENTES));
            coleccion.createIndex(Indexes.ascending("clinica_id", "estado", "creada_en"),
                    new IndexOptions().name("atencion_clinica_estado"));
            coleccion.createIndex(Indexes.compoundIndex(Indexes.ascending("socio_id"), Indexes.descending("atendida_en")),
                    new IndexOptions().name("atencion_socio_atendida"));
        } catch (DataAccessException | com.mongodb.MongoException error) {
            REGISTRO.error("No se pudieron crear los índices de atenciones_clinica: {}", error.getMessage());
        }
    }
}
