package com.pikafit.usuario.resultado.infrastructure.web;

import com.pikafit.usuario.resultado.application.AlmacenResultados.ArchivoGuardado;
import com.pikafit.usuario.resultado.application.ArchivoSubido;
import com.pikafit.usuario.resultado.application.ResultadosService;
import com.pikafit.usuario.resultado.application.ResultadosService.MisResultados;
import com.pikafit.usuario.resultado.domain.ReglasArchivo;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.nio.charset.StandardCharsets;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Resultados médicos", description = "PDF del chequeo general del socio (solo los usa el asistente)")
@RestController
@RequestMapping("/api/v1/resultados")
class ResultadoController {

    private final ResultadosService resultados;

    ResultadoController(ResultadosService resultados) {
        this.resultados = resultados;
    }

    @Operation(summary = "Mis resultados", description = "Si están vigentes, hasta cuándo, y los archivos subidos.")
    @GetMapping
    MisResultadosResponse ver(@AuthenticationPrincipal SocioAutenticado socio) {
        return respuesta(resultados.misResultados(socio.socioId()));
    }

    @Operation(summary = "Subir resultados",
            description = "Uno o más PDF en el campo \"archivos\" (multipart/form-data). Si alguno no es válido, "
                    + "no se guarda ninguno.")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    MisResultadosResponse subir(@AuthenticationPrincipal SocioAutenticado socio,
                                @RequestPart(name = "archivos", required = false) List<MultipartFile> archivos) {
        List<ArchivoSubido> subidos = archivos == null ? List.of() : archivos.stream()
                .map(archivo -> new ArchivoSubido(archivo.getOriginalFilename(), archivo.getSize(), archivo))
                .toList();
        return respuesta(resultados.subir(socio.socioId(), subidos));
    }

    @Operation(summary = "Ver un PDF", description = "Solo los archivos del propio socio.")
    @GetMapping("/{codigo}/archivo")
    ResponseEntity<InputStreamResource> archivo(@AuthenticationPrincipal SocioAutenticado socio,
                                                @PathVariable String codigo) {
        ArchivoGuardado archivo = resultados.abrir(socio.socioId(), codigo);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(archivo.datos().tamanoBytes())
                .cacheControl(CacheControl.noStore())  // datos de salud: que no queden en cachés intermedias
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(archivo.datos().nombre(), StandardCharsets.UTF_8).build().toString())
                .body(new InputStreamResource(archivo.contenido()));
    }

    @Operation(summary = "Eliminar un PDF")
    @DeleteMapping("/{codigo}")
    MisResultadosResponse eliminar(@AuthenticationPrincipal SocioAutenticado socio, @PathVariable String codigo) {
        return respuesta(resultados.eliminar(socio.socioId(), codigo));
    }

    private static MisResultadosResponse respuesta(MisResultados mis) {
        return new MisResultadosResponse(
                mis.estado().situacion().name().toLowerCase(Locale.ROOT),
                mis.estado().vigenteHasta() == null ? null : mis.estado().vigenteHasta().toString(),
                mis.estado().mensaje(),
                mis.maximoArchivos(),
                mis.tamanoMaximoMb(),
                mis.archivos().stream()
                        .map(archivo -> new MisResultadosResponse.ArchivoResponse(archivo.codigo(), archivo.nombre(),
                                archivo.tamanoBytes(), ReglasArchivo.tamanoTexto(archivo.tamanoBytes()),
                                archivo.subidoEn().truncatedTo(ChronoUnit.SECONDS).toString()))
                        .toList());
    }
}
