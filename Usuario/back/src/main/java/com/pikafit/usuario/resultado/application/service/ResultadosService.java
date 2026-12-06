package com.pikafit.usuario.resultado.application.service;

import com.pikafit.usuario.parametro.api.Parametro;
import com.pikafit.usuario.parametro.api.ParametroConsulta;
import com.pikafit.usuario.resultado.api.EstadoResultados.Situacion;
import com.pikafit.usuario.resultado.api.EstadoResultados;
import com.pikafit.usuario.resultado.api.ResultadoPdf;
import com.pikafit.usuario.resultado.api.ResultadosConsulta;
import com.pikafit.usuario.resultado.application.dto.ArchivoSubido;
import com.pikafit.usuario.resultado.application.dto.MisResultados;
import com.pikafit.usuario.resultado.domain.model.ArchivoGuardado;
import com.pikafit.usuario.resultado.domain.model.ResultadoMedico;
import com.pikafit.usuario.resultado.domain.repository.AlmacenResultados;
import com.pikafit.usuario.resultado.domain.service.ReglasArchivo;
import com.pikafit.usuario.shared.exception.DatosInvalidosException;
import com.pikafit.usuario.shared.exception.NoEncontradoException;
import com.pikafit.usuario.shared.exception.OperacionNoPermitidaException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Los resultados médicos del socio. Cada socio solo ve, descarga y borra los suyos. Están vigentes durante los días
 * que indica el panel, contados desde el último envío.
 */
@Service
public class ResultadosService implements ResultadosConsulta {

    static final String CAMPO = "archivos";
    static final String NO_ENCONTRADO = "El archivo no existe o ya fue eliminado.";
    public static final String UNICO = "Es tu único archivo de resultados: sube otro antes de eliminarlo.";
    private static final Logger REGISTRO = LoggerFactory.getLogger(ResultadosService.class);
    private static final DateTimeFormatter FECHA =
            DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-PE"));

    private final AlmacenResultados almacen;
    private final ParametroConsulta parametros;
    private final Clock reloj;

    ResultadosService(AlmacenResultados almacen, ParametroConsulta parametros, Clock reloj) {
        this.almacen = almacen;
        this.parametros = parametros;
        this.reloj = reloj;
    }

    /** Lo que ve la pantalla "Mis resultados". */
    public MisResultados misResultados(String socioId) {
        return new MisResultados(estado(socioId), almacen.delSocio(socioId), ReglasArchivo.MAXIMO_GUARDADOS,
                parametros.valor(Parametro.ARCHIVO_TAMANO_MAXIMO_MB));
    }

    /** Sube uno o más PDF. Si alguno no cumple, no se guarda ninguno. */
    public MisResultados subir(String socioId, List<ArchivoSubido> archivos) {
        validar(socioId, archivos);
        List<ResultadoMedico> guardados = new ArrayList<>();
        try {
            for (ArchivoSubido archivo : archivos) {
                try (InputStream contenido = archivo.contenido().getInputStream()) {
                    guardados.add(almacen.guardar(socioId, ReglasArchivo.nombreLimpio(archivo.nombre()), contenido));
                }
            }
        } catch (IOException | RuntimeException error) {
            guardados.forEach(guardado -> almacen.eliminar(socioId, guardado.codigo()));  // todo o nada
            throw error instanceof IOException io ? new UncheckedIOException(io) : (RuntimeException) error;
        }
        REGISTRO.info("El socio {} subió {} archivo(s) de resultados", socioId, guardados.size());
        return misResultados(socioId);
    }

    public ArchivoGuardado abrir(String socioId, String codigo) {
        return almacen.abrir(socioId, codigo).orElseThrow(() -> new NoEncontradoException(NO_ENCONTRADO));
    }

    /**
     * Elimina uno de sus archivos. El único que tiene no se puede eliminar: sin resultados su chequeo quedaría
     * pendiente y se le cerraría su espacio.
     */
    public MisResultados eliminar(String socioId, String codigo) {
        List<String> suyos = codigos(socioId);
        if (!suyos.contains(codigo)) {
            throw new NoEncontradoException(NO_ENCONTRADO);
        }
        if (suyos.size() == 1) {
            throw new OperacionNoPermitidaException(UNICO);
        }
        if (!almacen.eliminar(socioId, codigo)) {
            throw new NoEncontradoException(NO_ENCONTRADO);
        }
        REGISTRO.info("El socio {} eliminó un archivo de resultados", socioId);
        return misResultados(socioId);
    }

    @Override
    public EstadoResultados estado(String socioId) {
        List<ResultadoMedico> guardados = almacen.delSocio(socioId);
        if (guardados.isEmpty()) {
            return new EstadoResultados(Situacion.PENDIENTE, null,
                    "Sube los resultados de tu chequeo general para continuar.");
        }
        LocalDate ultimoEnvio = LocalDate.ofInstant(guardados.getFirst().subidoEn(), reloj.getZone());
        LocalDate vigenteHasta = ultimoEnvio.plusDays(parametros.valor(Parametro.RESULTADOS_VIGENCIA_DIAS));
        if (LocalDate.now(reloj).isAfter(vigenteHasta)) {
            return new EstadoResultados(Situacion.VENCIDO, vigenteHasta,
                    "Tus resultados vencieron el " + FECHA.format(vigenteHasta)
                    + ". Hazte un nuevo chequeo y sube los resultados para continuar.");
        }
        return new EstadoResultados(Situacion.VIGENTE, vigenteHasta,
                "Tus resultados están vigentes hasta el " + FECHA.format(vigenteHasta) + ".");
    }

    @Override
    public List<String> codigos(String socioId) {
        return almacen.delSocio(socioId).stream().map(ResultadoMedico::codigo).toList();
    }

    @Override
    public List<ResultadoPdf> recientes(String socioId, long maximoBytes) {
        List<ResultadoPdf> pdfs = new ArrayList<>();
        long total = 0;
        for (ResultadoMedico resultado : almacen.delSocio(socioId)) {
            total += resultado.tamanoBytes();
            if (!pdfs.isEmpty() && total > maximoBytes) {
                break;
            }
            almacen.abrir(socioId, resultado.codigo()).ifPresent(archivo -> {
                try (InputStream contenido = archivo.contenido()) {
                    pdfs.add(new ResultadoPdf(resultado.codigo(), resultado.nombre(), contenido.readAllBytes()));
                } catch (IOException error) {
                    throw new UncheckedIOException(error);
                }
            });
        }
        return pdfs;
    }

    private void validar(String socioId, List<ArchivoSubido> archivos) {
        if (archivos == null || archivos.isEmpty()) {
            throw new DatosInvalidosException(CAMPO, "Adjunta al menos un PDF con tus resultados.");
        }
        if (archivos.size() > ReglasArchivo.MAXIMO_POR_ENVIO) {
            throw new DatosInvalidosException(CAMPO,
                    "Sube como máximo " + ReglasArchivo.MAXIMO_POR_ENVIO + " archivos a la vez.");
        }
        if (almacen.contar(socioId) + archivos.size() > ReglasArchivo.MAXIMO_GUARDADOS) {
            throw new DatosInvalidosException(CAMPO, "Puedes guardar hasta " + ReglasArchivo.MAXIMO_GUARDADOS
                    + " archivos. Elimina alguno para subir otros.");
        }
        int maximoMb = parametros.valor(Parametro.ARCHIVO_TAMANO_MAXIMO_MB);
        List<String> errores = new ArrayList<>();
        for (ArchivoSubido archivo : archivos) {
            String nombre = ReglasArchivo.nombreLimpio(archivo.nombre());
            if (archivo.tamanoBytes() == 0) {
                errores.add("«" + nombre + "» está vacío.");
            } else if (archivo.tamanoBytes() > maximoMb * 1024L * 1024L) {
                errores.add("«" + nombre + "» pesa más de " + maximoMb + " MB.");
            } else if (!esPdf(archivo)) {
                errores.add("«" + nombre + "» no es un PDF.");
            }
        }
        if (!errores.isEmpty()) {
            throw new DatosInvalidosException(Map.of(CAMPO, errores));
        }
    }

    private static boolean esPdf(ArchivoSubido archivo) {
        try (InputStream contenido = archivo.contenido().getInputStream()) {
            return ReglasArchivo.esPdf(contenido);
        } catch (IOException error) {
            return false;
        }
    }
}
