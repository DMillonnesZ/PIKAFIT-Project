package com.pikafit.usuario.comunicado.application.service;

import com.pikafit.usuario.comunicado.api.ComunicadoConsulta;
import com.pikafit.usuario.comunicado.api.ComunicadoResumen;
import com.pikafit.usuario.comunicado.application.dto.AvisosComunicados;
import com.pikafit.usuario.comunicado.application.dto.PaginaComunicados;
import com.pikafit.usuario.comunicado.domain.model.Comunicado;
import com.pikafit.usuario.comunicado.domain.repository.ComunicadoRepository;
import com.pikafit.usuario.comunicado.domain.repository.LecturaRepository;
import com.pikafit.usuario.shared.exception.NoEncontradoException;
import com.pikafit.usuario.shared.util.Identificadores;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Comunicados que ve el socio: publicados, aún visibles y para todas las sedes o la suya (la regla de visibilidad
 * la cumple el repositorio). Aquí se arma la paginación y los textos.
 */
@Service
public class ComunicadoService implements ComunicadoConsulta {

    public static final int TAMANO_PAGINA = 20;
    /** Avisos por consulta y hasta cuándo atrás se avisa (un equipo apagado varios días no recibe lo antiguo). */
    static final int AVISOS_POR_CONSULTA = 10;
    static final Duration ANTIGUEDAD_AVISOS = Duration.ofDays(1);
    /** Hasta cuándo atrás cuentan como no leídos (un socio nuevo no arranca con todo el historial pendiente). */
    static final Duration ANTIGUEDAD_NO_LEIDOS = Duration.ofDays(30);

    private final ComunicadoRepository comunicados;
    private final LecturaRepository lecturas;
    private final Clock reloj;

    ComunicadoService(ComunicadoRepository comunicados, LecturaRepository lecturas, Clock reloj) {
        this.comunicados = comunicados;
        this.lecturas = lecturas;
        this.reloj = reloj;
    }

    /** Los publicados para él desde la última vez que abrió sus comunicados (o de los últimos 30 días). */
    public long noLeidos(String socioId, String sedeId) {
        Instant ahora = Instant.now(reloj);
        Instant limite = ahora.minus(ANTIGUEDAD_NO_LEIDOS);
        Instant desde = lecturas.vistosHasta(socioId).filter(vistos -> vistos.isAfter(limite)).orElse(limite);
        return comunicados.contarPublicadosDesde(sedeId, desde, ahora);
    }

    /** Abrió sus comunicados: todos quedan leídos. */
    public void marcarVistos(String socioId) {
        lecturas.marcarVistos(socioId, Instant.now(reloj));
    }

    /** pagina empieza en 1; del más reciente al más antiguo. */
    public PaginaComunicados listar(String sedeId, int pagina) {
        int numero = Math.max(1, pagina);
        Instant ahora = Instant.now(reloj);
        long total = comunicados.contarVisibles(sedeId, ahora);
        List<Comunicado> lista = comunicados.visibles(sedeId, ahora, (numero - 1) * TAMANO_PAGINA, TAMANO_PAGINA);
        return new PaginaComunicados(lista, numero, total, (long) numero * TAMANO_PAGINA < total);
    }

    public Comunicado detalle(String sedeId, String identificador) {
        return Identificadores.extraerCodigo(identificador)
                .flatMap(codigo -> comunicados.visiblePorCodigo(sedeId, codigo, Instant.now(reloj)))
                .orElseThrow(() -> new NoEncontradoException("El comunicado no existe o ya no está disponible."));
    }

    /**
     * Los comunicados con "Avisar al celular" publicados desde la última consulta de este equipo. Sin desde (la
     * primera vez) no avisa nada: solo marca el punto de partida. Un borrador nunca avisa: se avisa al publicarse.
     */
    public AvisosComunicados avisos(String sedeId, Instant desde) {
        Instant ahora = Instant.now(reloj);
        if (desde == null) {
            return new AvisosComunicados(List.of(), ahora);
        }
        Instant limite = ahora.minus(ANTIGUEDAD_AVISOS);
        List<Comunicado> nuevos = comunicados.paraAvisar(sedeId, desde.isBefore(limite) ? limite : desde, ahora,
                AVISOS_POR_CONSULTA);
        // Si hubo más de los que caben, la siguiente consulta sigue desde el último avisado
        Instant revisado = nuevos.size() == AVISOS_POR_CONSULTA ? nuevos.getLast().getFechaPublicacion() : ahora;
        return new AvisosComunicados(nuevos, revisado);
    }

    @Override
    public List<ComunicadoResumen> recientes(String sedeId, int cantidad) {
        return comunicados.visibles(sedeId, Instant.now(reloj), 0, cantidad).stream()
                .map(comunicado -> new ComunicadoResumen(comunicado.identificador(), comunicado.getTitulo(),
                        comunicado.getTipo(), comunicado.tipoTexto(), comunicado.fechaTexto(reloj.getZone()),
                        comunicado.getFoto()))
                .toList();
    }
}
