package com.pikafit.usuario.cuenta.infrastructure.persistence.repository;

import com.pikafit.usuario.cuenta.domain.model.SolicitudCodigo;
import com.pikafit.usuario.cuenta.domain.repository.SolicitudCodigoRepository;
import com.pikafit.usuario.cuenta.infrastructure.persistence.document.SolicitudCodigoDocument;
import com.pikafit.usuario.cuenta.infrastructure.persistence.mapper.CuentaDocumentMapper;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

/**
 * Adaptador: cumple el puerto SolicitudCodigoRepository sobre "solicitudes_codigo_socio" de MongoDB. Toma cada
 * solicitud con findAndModify (atómico): aunque haya dos instancias del back, nunca se envían dos códigos.
 */
@Component
class SolicitudCodigoRepositoryAdapter implements SolicitudCodigoRepository {

    private final MongoTemplate mongo;

    SolicitudCodigoRepositoryAdapter(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public Optional<SolicitudCodigo> tomarSiguiente(Instant ahora, Duration reintento) {
        Query pendiente = Query.query(Criteria.where("atendida_en").isNull().orOperator(
                        Criteria.where("procesando_desde").isNull(),
                        Criteria.where("procesando_desde").lt(ahora.minus(reintento))))
                .with(Sort.by("fecha_solicitud"));
        return Optional.ofNullable(mongo.findAndModify(pendiente, Update.update("procesando_desde", ahora),
                FindAndModifyOptions.options().returnNew(true), SolicitudCodigoDocument.class))
                .map(CuentaDocumentMapper::aDominio);
    }

    @Override
    public void terminar(String id, String resultado, Instant ahora) {
        mongo.updateFirst(Query.query(Criteria.where("_id").is(new ObjectId(id))),
                Update.update("atendida_en", ahora).set("resultado", resultado), SolicitudCodigoDocument.class);
    }
}
