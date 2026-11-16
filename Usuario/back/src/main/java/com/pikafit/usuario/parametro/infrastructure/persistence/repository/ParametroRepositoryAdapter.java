package com.pikafit.usuario.parametro.infrastructure.persistence.repository;

import com.pikafit.usuario.parametro.domain.repository.ParametroRepository;
import java.util.Optional;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

/** Adaptador: lee la colección "parametros" del panel ({"clave": "...", "valor": 10}). Nunca escribe. */
@Component
class ParametroRepositoryAdapter implements ParametroRepository {

    private static final String COLECCION = "parametros";

    private final MongoTemplate mongo;

    ParametroRepositoryAdapter(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public Optional<Integer> valorGuardado(String clave) {
        Query consulta = new Query(Criteria.where("clave").is(clave));
        consulta.fields().include("valor");
        Document guardado = mongo.findOne(consulta, Document.class, COLECCION);
        return guardado != null && guardado.get("valor") instanceof Number numero ? Optional.of(numero.intValue())
                : Optional.empty();
    }
}
