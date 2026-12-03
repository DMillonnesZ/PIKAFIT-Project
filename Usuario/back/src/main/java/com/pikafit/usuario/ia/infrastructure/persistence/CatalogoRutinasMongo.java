package com.pikafit.usuario.ia.infrastructure.persistence;

import com.pikafit.usuario.ia.domain.model.RutinaCatalogo;
import com.pikafit.usuario.ia.domain.repository.CatalogoRutinas;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

/**
 * Adaptador: lee del panel las rutinas publicadas de la sede ("rutinas", eliminada false), sus máquinas ("maquinas")
 * y los nombres de categorías y grupos musculares ("opciones_maquina"). Solo lectura.
 */
@Component
class CatalogoRutinasMongo implements CatalogoRutinas {

    /** Lo que cabe en un análisis: las más nuevas de la sede. */
    static final int MAXIMO_RUTINAS = 60;

    private final MongoTemplate mongo;

    CatalogoRutinasMongo(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Override
    public List<RutinaCatalogo> deLaSede(String sedeId) {
        if (sedeId == null || !ObjectId.isValid(sedeId)) {
            return List.of();
        }
        Query publicadas = Query.query(Criteria.where("sede_id").is(new ObjectId(sedeId)).and("eliminada").is(false))
                .with(Sort.by(Sort.Direction.DESC, "fecha_creacion")).limit(MAXIMO_RUTINAS);
        List<Document> rutinas = mongo.find(publicadas, Document.class, "rutinas");
        Set<ObjectId> idsMaquinas = new HashSet<>();
        rutinas.forEach(rutina -> ejercicios(rutina).forEach(ejercicio -> {
            if (ejercicio.get("maquina_id") instanceof ObjectId id) {
                idsMaquinas.add(id);
            }
        }));
        Map<ObjectId, Document> maquinas = porId(idsMaquinas.isEmpty() ? List.of()
                : mongo.find(Query.query(Criteria.where("_id").in(idsMaquinas)), Document.class, "maquinas"));
        Set<ObjectId> idsOpciones = new HashSet<>();
        maquinas.values().forEach(maquina -> {
            if (maquina.get("categoria_id") instanceof ObjectId id) {
                idsOpciones.add(id);
            }
            idsOpciones.addAll(maquina.getList("grupos_ids", ObjectId.class, List.of()));
        });
        Map<ObjectId, Document> opciones = porId(idsOpciones.isEmpty() ? List.of()
                : mongo.find(Query.query(Criteria.where("_id").in(idsOpciones)), Document.class, "opciones_maquina"));
        return rutinas.stream().map(rutina -> aRutina(rutina, maquinas, opciones)).toList();
    }

    private static RutinaCatalogo aRutina(Document rutina, Map<ObjectId, Document> maquinas,
                                          Map<ObjectId, Document> opciones) {
        List<RutinaCatalogo.Ejercicio> ejercicios = ejercicios(rutina).stream().map(ejercicio -> {
            Document maquina = ejercicio.get("maquina_id") instanceof ObjectId id ? maquinas.get(id) : null;
            String categoria = "";
            List<String> grupos = List.of();
            if (maquina != null) {
                categoria = nombre(opciones, maquina.get("categoria_id"));
                grupos = maquina.getList("grupos_ids", ObjectId.class, List.of()).stream()
                        .map(grupo -> nombre(opciones, grupo)).filter(texto -> !texto.isEmpty()).toList();
            }
            return new RutinaCatalogo.Ejercicio(texto(ejercicio, "nombre"),
                    maquina == null ? "" : texto(maquina, "nombre"), categoria, grupos,
                    maquina == null ? "" : texto(maquina, "impacto"), numero(ejercicio, "series"),
                    texto(ejercicio, "repeticiones"), numero(ejercicio, "descanso_segundos"),
                    maquina == null ? "" : texto(maquina, "foto"), texto(ejercicio, "medio"),
                    texto(ejercicio, "medio_tipo"));
        }).toList();
        return new RutinaCatalogo(texto(rutina, "codigo"), texto(rutina, "nombre"), texto(rutina, "descripcion"),
                texto(rutina, "objetivo"), texto(rutina, "nivel"), numero(rutina, "duracion_minutos"),
                texto(rutina, "portada"), texto(rutina, "portada_tipo"), ejercicios);
    }

    private static List<Document> ejercicios(Document rutina) {
        return rutina.getList("ejercicios", Document.class, List.of());
    }

    private static Map<ObjectId, Document> porId(List<Document> documentos) {
        Map<ObjectId, Document> mapa = new HashMap<>();
        documentos.forEach(documento -> mapa.put(documento.getObjectId("_id"), documento));
        return mapa;
    }

    private static String nombre(Map<ObjectId, Document> opciones, Object id) {
        Document opcion = id instanceof ObjectId clave ? opciones.get(clave) : null;
        return opcion == null ? "" : texto(opcion, "nombre");
    }

    private static String texto(Document documento, String campo) {
        return Objects.toString(documento.get(campo), "");
    }

    private static int numero(Document documento, String campo) {
        return documento.get(campo) instanceof Number valor ? valor.intValue() : 0;
    }
}
