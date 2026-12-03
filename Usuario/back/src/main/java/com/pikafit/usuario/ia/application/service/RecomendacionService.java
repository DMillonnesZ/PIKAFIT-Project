package com.pikafit.usuario.ia.application.service;

import com.pikafit.usuario.ia.application.dto.EstadoRecomendacion;
import com.pikafit.usuario.ia.application.port.ModeloIa;
import com.pikafit.usuario.ia.domain.model.Recomendacion;
import com.pikafit.usuario.ia.domain.model.RutinaCatalogo;
import com.pikafit.usuario.ia.domain.repository.CatalogoRutinas;
import com.pikafit.usuario.ia.domain.repository.RecomendacionRepository;
import com.pikafit.usuario.ia.domain.service.DatosDelSocio;
import com.pikafit.usuario.ia.domain.service.GarantiaRecomendadas;
import com.pikafit.usuario.ia.domain.service.PromptRecomendacion;
import com.pikafit.usuario.resultado.api.ResultadoPdf;
import com.pikafit.usuario.resultado.api.ResultadosConsulta;
import com.pikafit.usuario.shared.exception.OperacionNoPermitidaException;
import com.pikafit.usuario.shared.exception.ServicioNoDisponibleException;
import com.pikafit.usuario.socio.api.FichaDesdeResultados;
import com.pikafit.usuario.socio.api.FichaSocio;
import com.pikafit.usuario.socio.api.SocioConsulta;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Rutinas recomendadas y restringidas según los resultados médicos del socio. El análisis lo hace la IA leyendo sus
 * PDF más recientes y el catálogo del gimnasio; se guarda y se reutiliza hasta que el socio pide uno nuevo. Los datos
 * del socio que aparezcan en sus resultados completan lo que falta en su perfil.
 */
@Service
public class RecomendacionService {

    /** Lo que se envía a la IA entre todos los PDF (los más recientes primero). */
    static final long MAXIMO_BYTES_PDF = 15L * 1024 * 1024;
    /** Mismo pedido dentro de este tiempo: se devuelve el análisis guardado sin volver a llamar a la IA. */
    static final Duration ESPERA_MISMO_PEDIDO = Duration.ofMinutes(1);
    static final String NO_DISPONIBLE = "El análisis con IA no está disponible por ahora.";
    static final String SIN_RESULTADOS = "Sube los resultados de tu chequeo para que la IA te recomiende rutinas.";
    private static final String PDF = "application/pdf";
    private static final Logger REGISTRO = LoggerFactory.getLogger(RecomendacionService.class);

    private final ModeloIa modelo;
    private final ResultadosConsulta resultados;
    private final CatalogoRutinas catalogo;
    private final RecomendacionRepository recomendaciones;
    private final SocioConsulta socios;
    private final FichaDesdeResultados fichas;
    private final Clock reloj;

    RecomendacionService(ModeloIa modelo, ResultadosConsulta resultados, CatalogoRutinas catalogo,
                         RecomendacionRepository recomendaciones, SocioConsulta socios, FichaDesdeResultados fichas,
                         Clock reloj) {
        this.modelo = modelo;
        this.resultados = resultados;
        this.catalogo = catalogo;
        this.recomendaciones = recomendaciones;
        this.socios = socios;
        this.fichas = fichas;
        this.reloj = reloj;
    }

    public EstadoRecomendacion consultar(String socioId) {
        return estado(recomendaciones.delSocio(socioId).orElse(null), resultados.codigos(socioId));
    }

    /**
     * Analiza sus resultados con la IA. objetivo es opcional (uno de los objetivos de las rutinas): si no lo elige, se
     * usa el de su perfil. La IA también recibe lo que contó en su perfil (edad, peso, altura y alergias).
     */
    public EstadoRecomendacion analizar(String socioId, String objetivo) {
        if (!modelo.habilitado()) {
            throw new ServicioNoDisponibleException(NO_DISPONIBLE);
        }
        FichaSocio ficha = socios.ficha(socioId).orElse(null);
        String meta = RutinaCatalogo.objetivoValido(objetivo) ? objetivo
                : ficha != null && RutinaCatalogo.objetivoValido(ficha.objetivo()) ? ficha.objetivo() : null;
        List<String> codigos = resultados.codigos(socioId);
        if (codigos.isEmpty()) {
            throw new OperacionNoPermitidaException(SIN_RESULTADOS);
        }
        Instant ahora = Instant.now(reloj);
        Recomendacion guardada = recomendaciones.delSocio(socioId).orElse(null);
        if (guardada != null && mismosResultados(guardada, codigos) && Objects.equals(guardada.objetivo(), meta)
                && guardada.generadaEn().plus(ESPERA_MISMO_PEDIDO).isAfter(ahora)) {
            return estado(guardada, codigos);
        }
        List<RutinaCatalogo> rutinas = catalogo.publicadas();
        List<ResultadoPdf> pdfs = resultados.recientes(socioId, MAXIMO_BYTES_PDF);
        String respuesta = modelo.generar(PromptRecomendacion.INSTRUCCIONES,
                List.of(new ModeloIa.Turno(true, PromptRecomendacion.pedido(rutinas, meta,
                        DatosDelSocio.texto(ficha, LocalDate.ofInstant(ahora, reloj.getZone()))))),
                pdfs.stream().map(pdf -> new ModeloIa.Documento(pdf.nombre(), PDF, pdf.contenido())).toList(), 0.2);
        Recomendacion nueva = PromptRecomendacion.leer(respuesta, rutinas, codigos, meta, ahora);
        recomendaciones.guardar(socioId, nueva);
        // Lo que sus resultados dicen de él (peso, altura, nacimiento, alergias) llena lo que falta en su perfil
        fichas.completar(socioId, PromptRecomendacion.datos(respuesta));
        REGISTRO.info("Análisis con IA del socio {}: {} recomendadas y {} restringidas de {} rutinas", socioId,
                nueva.recomendadas().size(), nueva.restringidas().size(), rutinas.size());
        return new EstadoRecomendacion(true, true, false, nueva, porCodigo(rutinas));
    }

    /** El último análisis del socio (para el Coach IA), con sus rutinas recomendadas; null si nunca se hizo. */
    public Recomendacion ultima(String socioId) {
        Recomendacion guardada = recomendaciones.delSocio(socioId).orElse(null);
        return guardada == null ? null : GarantiaRecomendadas.completar(guardada, catalogo.publicadas());
    }

    private EstadoRecomendacion estado(Recomendacion guardada, List<String> codigos) {
        List<RutinaCatalogo> publicadas = guardada == null ? List.of() : catalogo.publicadas();
        // Los análisis anteriores también muestran siempre rutinas recomendadas
        Recomendacion recomendacion = GarantiaRecomendadas.completar(guardada, publicadas);
        return new EstadoRecomendacion(modelo.habilitado(), !codigos.isEmpty(),
                recomendacion != null && !mismosResultados(recomendacion, codigos), recomendacion,
                porCodigo(publicadas));
    }

    private static boolean mismosResultados(Recomendacion recomendacion, List<String> codigos) {
        return new HashSet<>(recomendacion.resultados()).equals(new HashSet<>(codigos));
    }

    private static Map<String, RutinaCatalogo> porCodigo(List<RutinaCatalogo> rutinas) {
        return rutinas.stream().collect(Collectors.toMap(RutinaCatalogo::codigo, Function.identity(), (a, b) -> a));
    }
}
