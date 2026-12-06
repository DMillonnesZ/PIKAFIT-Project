package com.pikafit.usuario.cuenta.infrastructure.persistence.repository;

import com.pikafit.usuario.cuenta.domain.model.IntentosAcceso;
import com.pikafit.usuario.cuenta.domain.repository.IntentosAccesoRepository;
import com.pikafit.usuario.cuenta.infrastructure.persistence.document.IntentosAccesoDocument;
import java.util.Optional;
import org.springframework.data.mongodb.core.FindAndReplaceOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

/** Adaptador: cumple el puerto IntentosAccesoRepository sobre la colección "intentos_acceso_socio" de MongoDB. */
@Component
class IntentosAccesoRepositoryAdapter implements IntentosAccesoRepository {

    private final MongoTemplate mongo;

    IntentosAccesoRepositoryAdapter(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public Optional<IntentosAcceso> buscar(String correo, String ip) {
        return Optional.ofNullable(mongo.findOne(delCorreo(correo, ip), IntentosAccesoDocument.class))
                .map(d -> IntentosAcceso.restaurar(d.getCorreo(), d.getIp(), d.getFallidos(), d.getUltimoFallo(),
                        d.getBloqueadoHasta(), d.getExpira()));
    }

    @Override
    public void guardar(IntentosAcceso intentos) {
        // Reemplazo con upsert por correo + IP: dos fallos a la vez no crean registros repetidos
        IntentosAccesoDocument documento = new IntentosAccesoDocument(null, intentos.getCorreo(), intentos.getIp(),
                intentos.getFallidos(), intentos.getUltimoFallo(), intentos.getBloqueadoHasta(), intentos.getExpira());
        mongo.findAndReplace(delCorreo(intentos.getCorreo(), intentos.getIp()), documento,
                FindAndReplaceOptions.options().upsert());
    }

    @Override
    public void borrarDelCorreo(String correo) {
        mongo.remove(Query.query(Criteria.where("correo").is(correo)), IntentosAccesoDocument.class);
    }

    private static Query delCorreo(String correo, String ip) {
        return Query.query(Criteria.where("correo").is(correo).and("ip").is(ip));
    }
}
