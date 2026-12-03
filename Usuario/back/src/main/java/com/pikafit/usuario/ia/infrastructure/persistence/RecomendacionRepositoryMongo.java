package com.pikafit.usuario.ia.infrastructure.persistence;

import com.pikafit.usuario.ia.domain.model.Recomendacion;
import com.pikafit.usuario.ia.domain.model.Recomendacion.Motivo;
import com.pikafit.usuario.ia.domain.repository.RecomendacionRepository;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import java.util.Date;
import java.util.List;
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
 * Adaptador: el último análisis de cada socio en "recomendaciones_socio" (uno por socio, índice único por socio_id).
 * Campos: socio_id, resumen, cuidados, recomendadas y restringidas ([{rutina_codigo, motivo}]), resultados (códigos
 * de los PDF analizados), objetivo y generada_en.
 */
@Component
class RecomendacionRepositoryMongo implements RecomendacionRepository {

    static final String COLECCION = "recomendaciones_socio";

    private final MongoTemplate mongo;

    RecomendacionRepositoryMongo(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @EventListener(ApplicationReadyEvent.class)
    void crearIndices() {
        mongo.indexOps(COLECCION).createIndex(new Index().on("socio_id", Sort.Direction.ASC).unique()
                .named("socio_unico"));
    }

    @Override
    public Optional<Recomendacion> delSocio(String socioId) {
        if (!ObjectId.isValid(socioId)) {
            return Optional.empty();
        }
        Document guardado = mongo.getCollection(COLECCION).find(Filters.eq("socio_id", new ObjectId(socioId))).first();
        return Optional.ofNullable(guardado).map(RecomendacionRepositoryMongo::aDominio);
    }

    @Override
    public void guardar(String socioId, Recomendacion recomendacion) {
        ObjectId socio = new ObjectId(socioId);
        Document documento = new Document("socio_id", socio)
                .append("resumen", recomendacion.resumen())
                .append("cuidados", recomendacion.cuidados())
                .append("recomendadas", motivos(recomendacion.recomendadas()))
                .append("restringidas", motivos(recomendacion.restringidas()))
                .append("resultados", recomendacion.resultados())
                .append("objetivo", recomendacion.objetivo())
                .append("generada_en", Date.from(recomendacion.generadaEn()));
        mongo.getCollection(COLECCION).replaceOne(Filters.eq("socio_id", socio), documento,
                new ReplaceOptions().upsert(true));
    }

    private static List<Document> motivos(List<Motivo> motivos) {
        return motivos.stream()
                .map(motivo -> new Document("rutina_codigo", motivo.rutina()).append("motivo", motivo.motivo()))
                .toList();
    }

    private static Recomendacion aDominio(Document documento) {
        return new Recomendacion(
                documento.getString("resumen"),
                documento.getList("cuidados", String.class, List.of()),
                aMotivos(documento.getList("recomendadas", Document.class, List.of())),
                aMotivos(documento.getList("restringidas", Document.class, List.of())),
                documento.getList("resultados", String.class, List.of()),
                documento.getString("objetivo"),
                documento.getDate("generada_en").toInstant());
    }

    private static List<Motivo> aMotivos(List<Document> motivos) {
        return motivos.stream()
                .map(motivo -> new Motivo(motivo.getString("rutina_codigo"), motivo.getString("motivo")))
                .toList();
    }
}
