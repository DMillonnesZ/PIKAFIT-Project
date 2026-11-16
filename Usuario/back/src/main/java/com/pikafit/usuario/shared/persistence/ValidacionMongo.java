package com.pikafit.usuario.shared.persistence;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.dao.DataAccessException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

/**
 * Aplica en MongoDB la validación ($jsonSchema) de las colecciones de la app: un archivo por colección en
 * resources/mongo/esquemas (el nombre del archivo es el de la colección). Cada esquema es el contrato del documento:
 * Mongo rechaza cualquier escritura que no lo cumpla, venga de este back o de alguien conectado a la base.
 *
 * Las colecciones del panel las valida el panel (core/validacion.py). Se usa validationLevel "moderate": un
 * documento antiguo que no cumple se puede seguir corrigiendo, así un cambio de esquema nunca bloquea datos guardados.
 */
@Component
class ValidacionMongo {

    private static final Logger REGISTRO = LoggerFactory.getLogger(ValidacionMongo.class);
    private static final String UBICACION = "classpath:mongo/esquemas/*.json";

    private final MongoTemplate mongo;

    ValidacionMongo(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @EventListener(ApplicationReadyEvent.class)
    void aplicar() throws IOException {
        for (Resource archivo : new PathMatchingResourcePatternResolver().getResources(UBICACION)) {
            String coleccion = archivo.getFilename().replaceFirst("\\.json$", "");
            try (InputStream contenido = archivo.getInputStream()) {
                aplicar(coleccion, Document.parse(new String(contenido.readAllBytes(), StandardCharsets.UTF_8)));
            } catch (DataAccessException | IllegalStateException error) {
                // La app sigue funcionando sin la validación; casi siempre falta volver a ejecutar permisos.js
                REGISTRO.error("No se pudo aplicar la validación de \"{}\": {}", coleccion, error.getMessage());
            }
        }
    }

    private void aplicar(String coleccion, Document esquema) {
        if (!mongo.collectionExists(coleccion)) {
            mongo.createCollection(coleccion);
        }
        mongo.executeCommand(new Document("collMod", coleccion)
                .append("validator", new Document("$jsonSchema", esquema))
                .append("validationLevel", "moderate")
                .append("validationAction", "error"));
    }
}
