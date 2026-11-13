package com.pikafit.usuario.comunicado.application;

import com.pikafit.usuario.comunicado.api.ComunicadoConsulta;
import com.pikafit.usuario.comunicado.api.ComunicadoResumen;
import com.pikafit.usuario.comunicado.domain.Comunicado;
import com.pikafit.usuario.shared.exception.NoEncontradoException;
import com.pikafit.usuario.shared.util.Identificadores;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

/**
 * Comunicados que ve el socio, con la misma regla que describe el panel: no borrador ni archivado, ya publicado,
 * aún visible (sin fecha de fin o antes de ella) y para todas las sedes o la del socio.
 */
@Service
public class ComunicadoService implements ComunicadoConsulta {

    public static final int TAMANO_PAGINA = 20;
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final MongoTemplate mongo;
    private final Clock reloj;

    ComunicadoService(MongoTemplate mongo, Clock reloj) {
        this.mongo = mongo;
        this.reloj = reloj;
    }

    /** pagina empieza en 1; del más reciente al más antiguo. */
    public Pagina listar(String sedeId, int pagina) {
        int numero = Math.max(1, pagina);
        Query consulta = visibles(sedeId);
        long total = mongo.count(consulta, Comunicado.class);
        List<Comunicado> lista = mongo.find(Query.of(consulta)
                .with(Sort.by(Sort.Direction.DESC, "fecha_publicacion"))
                .skip((long) (numero - 1) * TAMANO_PAGINA).limit(TAMANO_PAGINA), Comunicado.class);
        return new Pagina(lista, numero, total, (long) numero * TAMANO_PAGINA < total);
    }

    public Comunicado detalle(String sedeId, String identificador) {
        return Identificadores.extraerCodigo(identificador)
                .map(codigo -> mongo.findOne(visibles(sedeId).addCriteria(Criteria.where("codigo").is(codigo)),
                        Comunicado.class))
                .orElseThrow(() -> new NoEncontradoException("El comunicado no existe o ya no está disponible."));
    }

    @Override
    public List<ComunicadoResumen> recientes(String sedeId, int cantidad) {
        return mongo.find(visibles(sedeId).with(Sort.by(Sort.Direction.DESC, "fecha_publicacion")).limit(cantidad),
                        Comunicado.class).stream()
                .map(comunicado -> new ComunicadoResumen(identificador(comunicado), comunicado.getTitulo(),
                        comunicado.getTipo(), comunicado.tipoTexto(), fechaTexto(comunicado),
                        comunicado.getFoto()))
                .toList();
    }

    public static String identificador(Comunicado comunicado) {
        return Identificadores.armar(comunicado.getCodigo(), comunicado.getTitulo());
    }

    /** "25/11/2026", con la fecha de Lima. */
    public String fechaTexto(Comunicado comunicado) {
        return comunicado.getFechaPublicacion() == null ? ""
                : DIA.format(LocalDate.ofInstant(comunicado.getFechaPublicacion(), reloj.getZone()));
    }

    private Query visibles(String sedeId) {
        Instant ahora = Instant.now(reloj);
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

    public record Pagina(List<Comunicado> comunicados, int pagina, long total, boolean hayMas) {
    }
}
