package com.pikafit.usuario.parametro.application;

import com.pikafit.usuario.parametro.api.Parametro;
import com.pikafit.usuario.parametro.api.ParametroConsulta;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

/** Lee "parametros" en cada consulta: un cambio en el panel rige de inmediato en la app. Nunca escribe. */
@Service
class ParametroConsultaService implements ParametroConsulta {

    private static final String COLECCION = "parametros";

    private final MongoTemplate mongo;

    ParametroConsultaService(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public int valor(Parametro parametro) {
        Query consulta = new Query(Criteria.where("clave").is(parametro.clave()));
        consulta.fields().include("valor");
        Document guardado = mongo.findOne(consulta, Document.class, COLECCION);
        if (guardado == null || !(guardado.get("valor") instanceof Number numero)) {
            return parametro.porDefecto();
        }
        return numero.intValue();
    }
}
