package com.pikafit.usuario.clinica.infrastructure.persistence.repository;

import com.pikafit.usuario.clinica.domain.model.AtencionClinica;
import com.pikafit.usuario.clinica.domain.repository.AtencionRepository;
import com.pikafit.usuario.clinica.infrastructure.persistence.document.AtencionClinicaDocument;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

/** Adaptador: cumple el puerto AtencionRepository sobre la colección "atenciones_clinica" de MongoDB. */
@Component
class AtencionRepositoryAdapter implements AtencionRepository {

    private static final String PENDIENTE = "pendiente";
    private static final String ATENDIDA = "atendida";

    private final MongoTemplate mongo;

    AtencionRepositoryAdapter(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public Optional<AtencionClinica> pendiente(String socioId, Instant ahora) {
        Query consulta = Query.query(Criteria.where("socio_id").is(new ObjectId(socioId)).and("estado").is(PENDIENTE)
                .and("vence_en").gt(ahora));
        return Optional.ofNullable(mongo.findOne(consulta, AtencionClinicaDocument.class)).map(this::aDominio);
    }

    @Override
    public void reemplazarPendiente(AtencionClinica atencion) {
        borrarPendiente(atencion.getSocioId());
        mongo.insert(new AtencionClinicaDocument(null, atencion.getCodigo(), new ObjectId(atencion.getSocioId()),
                new ObjectId(atencion.getClinicaId()), PENDIENTE, atencion.getCreadaEn(), atencion.getVenceEn(), null,
                null));
    }

    @Override
    public void borrarPendiente(String socioId) {
        mongo.remove(Query.query(Criteria.where("socio_id").is(new ObjectId(socioId)).and("estado").is(PENDIENTE)),
                AtencionClinicaDocument.class);
    }

    @Override
    public boolean marcarAtendida(AtencionClinica atencion) {
        Query consulta = Query.query(Criteria.where("codigo").is(atencion.getCodigo()).and("estado").is(PENDIENTE));
        Update cambio = Update.update("estado", ATENDIDA).set("atendida_en", atencion.getAtendidaEn());
        return mongo.updateFirst(consulta, cambio, AtencionClinicaDocument.class).getModifiedCount() == 1;
    }

    @Override
    public Optional<Instant> ultimaAtendida(String socioId) {
        if (socioId == null || !ObjectId.isValid(socioId)) {
            return Optional.empty();
        }
        Query consulta = Query.query(Criteria.where("socio_id").is(new ObjectId(socioId)).and("estado").is(ATENDIDA))
                .with(Sort.by(Sort.Direction.DESC, "atendida_en")).limit(1);
        return Optional.ofNullable(mongo.findOne(consulta, AtencionClinicaDocument.class))
                .map(AtencionClinicaDocument::getAtendidaEn);
    }

    private AtencionClinica aDominio(AtencionClinicaDocument d) {
        AtencionClinicaDocument.QrDocument qr = d.getQr();
        return new AtencionClinica(d.getCodigo(), d.getSocioId().toHexString(), d.getClinicaId().toHexString(),
                AtencionClinica.Estado.valueOf(d.getEstado().toUpperCase(Locale.ROOT)), d.getCreadaEn(),
                d.getVenceEn(), qr == null ? null : qr.tokenHash(), qr == null ? null : qr.expira(),
                d.getAtendidaEn());
    }
}
