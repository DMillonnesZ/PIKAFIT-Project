package com.pikafit.usuario.socio.infrastructure.persistence.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.pikafit.usuario.socio.domain.model.Ficha;
import com.pikafit.usuario.socio.domain.repository.FichaRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.Optional;
import org.bson.Document;
import org.bson.types.Binary;
import org.bson.types.ObjectId;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

/**
 * Adaptador: la ficha de cada socio en "perfiles_socio" (una por socio, índice único por socio_id). Es de la app:
 * el panel no la escribe. Campos: socio_id, fecha_nacimiento (medianoche UTC), peso_kg, altura_cm, objetivo,
 * alergias, foto (binario), foto_tipo y fecha_actualizacion; los que no llenó no se guardan.
 */
@Component
class FichaRepositoryMongo implements FichaRepository {

    static final String COLECCION = "perfiles_socio";

    private final MongoTemplate mongo;

    FichaRepositoryMongo(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @EventListener(ApplicationReadyEvent.class)
    void crearIndices() {
        mongo.indexOps(COLECCION).createIndex(new Index().on("socio_id", Sort.Direction.ASC).unique()
                .named("socio_unico"));
    }

    @Override
    public Optional<Ficha> delSocio(String socioId) {
        if (!ObjectId.isValid(socioId)) {
            return Optional.empty();
        }
        Document guardado = mongo.getCollection(COLECCION).find(Filters.eq("socio_id", new ObjectId(socioId))).first();
        return Optional.ofNullable(guardado).map(FichaRepositoryMongo::aDominio);
    }

    @Override
    public void guardar(String socioId, Ficha ficha, Instant ahora) {
        ObjectId socio = new ObjectId(socioId);
        Document documento = new Document("socio_id", socio);
        if (ficha.fechaNacimiento() != null) {
            documento.append("fecha_nacimiento", Date.from(ficha.fechaNacimiento().atStartOfDay(ZoneOffset.UTC)
                    .toInstant()));
        }
        agregar(documento, "peso_kg", ficha.pesoKg());
        agregar(documento, "altura_cm", ficha.alturaCm());
        agregar(documento, "objetivo", ficha.objetivo());
        agregar(documento, "alergias", ficha.alergias());
        if (ficha.foto() != null) {
            documento.append("foto", new Binary(ficha.foto())).append("foto_tipo", ficha.fotoTipo());
        }
        documento.append("fecha_actualizacion", Date.from(ahora));
        mongo.getCollection(COLECCION).replaceOne(Filters.eq("socio_id", socio), documento,
                new ReplaceOptions().upsert(true));
    }

    private static void agregar(Document documento, String campo, Object valor) {
        if (valor != null) {
            documento.append(campo, valor);
        }
    }

    private static Ficha aDominio(Document documento) {
        Date nacimiento = documento.getDate("fecha_nacimiento");
        Binary foto = documento.get("foto", Binary.class);
        Number peso = documento.get("peso_kg", Number.class);
        Number altura = documento.get("altura_cm", Number.class);
        return new Ficha(
                nacimiento == null ? null : LocalDate.ofInstant(nacimiento.toInstant(), ZoneOffset.UTC),
                peso == null ? null : peso.doubleValue(),
                altura == null ? null : altura.intValue(),
                documento.getString("objetivo"),
                documento.getString("alergias"),
                documento.getString("foto_tipo"),
                foto == null ? null : foto.getData());
    }
}
