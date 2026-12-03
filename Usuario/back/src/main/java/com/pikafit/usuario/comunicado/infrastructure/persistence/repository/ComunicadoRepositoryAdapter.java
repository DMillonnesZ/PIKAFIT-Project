package com.pikafit.usuario.comunicado.infrastructure.persistence.repository;

import com.pikafit.usuario.comunicado.domain.model.Comunicado;
import com.pikafit.usuario.comunicado.domain.repository.ComunicadoRepository;
import com.pikafit.usuario.comunicado.infrastructure.persistence.document.ComunicadoDocument;
import com.pikafit.usuario.comunicado.infrastructure.persistence.mapper.ComunicadoDocumentMapper;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

/**
 * Adaptador: cumple el puerto ComunicadoRepository sobre la colección "comunicados" de MongoDB. La consulta usa el
 * índice comunicado_publicados (borrador, archivado, sede_id, -fecha_publicacion) que crea el panel.
 */
@Component
class ComunicadoRepositoryAdapter implements ComunicadoRepository {

    private final MongoTemplate mongo;

    ComunicadoRepositoryAdapter(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public List<Comunicado> visibles(String sedeId, Instant ahora, int salto, int limite) {
        Query consulta = visiblesQuery(sedeId, ahora).with(Sort.by(Sort.Direction.DESC, "fecha_publicacion"))
                .skip(salto).limit(limite);
        return mongo.find(consulta, ComunicadoDocument.class).stream().map(ComunicadoDocumentMapper::aDominio).toList();
    }

    @Override
    public long contarVisibles(String sedeId, Instant ahora) {
        return mongo.count(visiblesQuery(sedeId, ahora), ComunicadoDocument.class);
    }

    @Override
    public Optional<Comunicado> visiblePorCodigo(String sedeId, String codigo, Instant ahora) {
        return Optional.ofNullable(mongo.findOne(visiblesQuery(sedeId, ahora).addCriteria(
                Criteria.where("codigo").is(codigo)), ComunicadoDocument.class)).map(ComunicadoDocumentMapper::aDominio);
    }

    @Override
    public List<Comunicado> paraAvisar(String sedeId, Instant desde, Instant ahora, int limite) {
        Query consulta = visiblesQuery(sedeId, ahora)
                .addCriteria(Criteria.where("notificar").is(true))
                .addCriteria(Criteria.where("fecha_publicacion").gt(desde))
                .with(Sort.by(Sort.Direction.ASC, "fecha_publicacion"))
                .limit(limite);
        return mongo.find(consulta, ComunicadoDocument.class).stream().map(ComunicadoDocumentMapper::aDominio).toList();
    }

    @Override
    public long contarPublicadosDesde(String sedeId, Instant desde, Instant ahora) {
        return mongo.count(visiblesQuery(sedeId, ahora).addCriteria(Criteria.where("fecha_publicacion").gt(desde)),
                ComunicadoDocument.class);
    }

    private static Query visiblesQuery(String sedeId, Instant ahora) {
        List<Object> sedes = new ArrayList<>();
        sedes.add(null);
        if (sedeId != null && ObjectId.isValid(sedeId)) {
            sedes.add(new ObjectId(sedeId));
        }
        return new Query(new Criteria().andOperator(
                Criteria.where("borrador").is(false),
                Criteria.where("archivado").is(false),
                Criteria.where("fecha_publicacion").lte(ahora),
                new Criteria().orOperator(Criteria.where("visible_hasta").is(null),
                        Criteria.where("visible_hasta").gt(ahora)),
                Criteria.where("sede_id").in(sedes)));
    }
}
