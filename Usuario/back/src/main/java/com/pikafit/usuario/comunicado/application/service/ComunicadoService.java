package com.pikafit.usuario.comunicado.application.service;

import com.pikafit.usuario.comunicado.api.ComunicadoConsulta;
import com.pikafit.usuario.comunicado.api.ComunicadoResumen;
import com.pikafit.usuario.comunicado.application.dto.PaginaComunicados;
import com.pikafit.usuario.comunicado.domain.model.Comunicado;
import com.pikafit.usuario.comunicado.domain.repository.ComunicadoRepository;
import com.pikafit.usuario.shared.exception.NoEncontradoException;
import com.pikafit.usuario.shared.util.Identificadores;
import java.time.Clock;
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

    private final ComunicadoRepository comunicados;
    private final Clock reloj;

    ComunicadoService(ComunicadoRepository comunicados, Clock reloj) {
        this.comunicados = comunicados;
        this.reloj = reloj;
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

    @Override
    public List<ComunicadoResumen> recientes(String sedeId, int cantidad) {
        return comunicados.visibles(sedeId, Instant.now(reloj), 0, cantidad).stream()
                .map(comunicado -> new ComunicadoResumen(comunicado.identificador(), comunicado.getTitulo(),
                        comunicado.getTipo(), comunicado.tipoTexto(), comunicado.fechaTexto(reloj.getZone()),
                        comunicado.getFoto()))
                .toList();
    }
}
