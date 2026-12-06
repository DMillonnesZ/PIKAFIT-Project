package com.pikafit.usuario.resultado.infrastructure.persistence.repository;

import com.mongodb.client.gridfs.model.GridFSFile;
import com.pikafit.usuario.resultado.domain.model.ArchivoGuardado;
import com.pikafit.usuario.resultado.domain.repository.AlmacenResultados;
import com.pikafit.usuario.resultado.domain.model.ResultadoMedico;
import com.pikafit.usuario.shared.util.Identificadores;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.convert.MongoConverter;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.stereotype.Component;

/**
 * PDF en GridFS (bucket "resultados_medicos"). Los datos del archivo van en metadata: socio_id (dueño), codigo
 * (identificador público), nombre, tamaño y fecha. Toda búsqueda filtra por socio_id: nadie llega a lo ajeno.
 */
@Component
public class AlmacenResultadosGridFs implements AlmacenResultados {

    static final String BUCKET = "resultados_medicos";
    private static final String TIPO = "application/pdf";

    private final GridFsTemplate gridFs;
    private final MongoTemplate mongo;
    private final Clock reloj;

    AlmacenResultadosGridFs(MongoDatabaseFactory fabrica, MongoConverter convertidor, MongoTemplate mongo, Clock reloj) {
        this.gridFs = new GridFsTemplate(fabrica, convertidor, BUCKET);
        this.mongo = mongo;
        this.reloj = reloj;
    }

    /** Índice para listar rápido los archivos de un socio, del más nuevo al más antiguo. */
    @EventListener(ApplicationReadyEvent.class)
    void crearIndices() {
        mongo.indexOps(BUCKET + ".files").createIndex(new Index()
                .on("metadata.socio_id", Sort.Direction.ASC).on("uploadDate", Sort.Direction.DESC)
                .named("socio_y_fecha"));
        mongo.indexOps(BUCKET + ".files").createIndex(new Index()
                .on("metadata.codigo", Sort.Direction.ASC).unique().named("codigo_unico"));
    }

    @Override
    public ResultadoMedico guardar(String socioId, String nombre, InputStream contenido) {
        Instant ahora = Instant.now(reloj);
        String codigo = Identificadores.nuevoCodigo();
        Document datos = new Document("socio_id", new ObjectId(socioId)).append("codigo", codigo)
                .append("nombre", nombre).append("subido_en", Date.from(ahora));
        ObjectId id = gridFs.store(contenido, codigo + ".pdf", TIPO, datos);
        GridFSFile guardado = gridFs.findOne(new Query(Criteria.where("_id").is(id)));
        return aResultado(guardado);
    }

    @Override
    public List<ResultadoMedico> delSocio(String socioId) {
        List<ResultadoMedico> lista = new ArrayList<>();
        gridFs.find(delSocioQuery(socioId).with(Sort.by(Sort.Direction.DESC, "metadata.subido_en")))
                .forEach(archivo -> lista.add(aResultado(archivo)));
        return lista;
    }

    @Override
    public long contar(String socioId) {
        return mongo.count(delSocioQuery(socioId), BUCKET + ".files");
    }

    @Override
    public Optional<ArchivoGuardado> abrir(String socioId, String codigo) {
        return buscar(socioId, codigo).map(archivo -> {
            GridFsResource recurso = gridFs.getResource(archivo);
            try {
                return new ArchivoGuardado(aResultado(archivo), recurso.getInputStream());
            } catch (IOException error) {
                throw new UncheckedIOException(error);
            }
        });
    }

    @Override
    public boolean eliminar(String socioId, String codigo) {
        Optional<GridFSFile> archivo = buscar(socioId, codigo);
        archivo.ifPresent(encontrado -> gridFs.delete(new Query(Criteria.where("_id").is(encontrado.getObjectId()))));
        return archivo.isPresent();
    }

    private Optional<GridFSFile> buscar(String socioId, String codigo) {
        if (codigo == null || !codigo.matches("[0-9a-z]{15}")) {
            return Optional.empty();
        }
        return Optional.ofNullable(gridFs.findOne(delSocioQuery(socioId).addCriteria(
                Criteria.where("metadata.codigo").is(codigo))));
    }

    private static Query delSocioQuery(String socioId) {
        ObjectId dueno = ObjectId.isValid(socioId) ? new ObjectId(socioId) : new ObjectId();
        return new Query(Criteria.where("metadata.socio_id").is(dueno));
    }

    private static ResultadoMedico aResultado(GridFSFile archivo) {
        Document datos = archivo.getMetadata();
        return new ResultadoMedico(datos.getString("codigo"), datos.getString("nombre"), archivo.getLength(),
                datos.getDate("subido_en").toInstant());
    }
}
