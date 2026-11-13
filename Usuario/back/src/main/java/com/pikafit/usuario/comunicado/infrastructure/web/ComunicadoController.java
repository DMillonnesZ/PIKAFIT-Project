package com.pikafit.usuario.comunicado.infrastructure.web;

import com.pikafit.usuario.comunicado.application.ComunicadoService;
import com.pikafit.usuario.comunicado.domain.Comunicado;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.web.ArchivosPanel;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.temporal.ChronoUnit;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Comunicados", description = "Avisos, promociones y eventos del gimnasio")
@RestController
@RequestMapping("/api/v1/comunicados")
class ComunicadoController {

    private final ComunicadoService comunicados;
    private final ArchivosPanel archivos;

    ComunicadoController(ComunicadoService comunicados, ArchivosPanel archivos) {
        this.comunicados = comunicados;
        this.archivos = archivos;
    }

    @Operation(summary = "Comunicados para mí", description = "De todas las sedes y de la mía, del más reciente al "
            + "más antiguo, de 20 en 20.")
    @GetMapping
    ComunicadosResponse listar(@AuthenticationPrincipal SocioAutenticado socio,
                               @RequestParam(defaultValue = "1") int pagina) {
        ComunicadoService.Pagina resultado = comunicados.listar(socio.sedeId(), pagina);
        return new ComunicadosResponse(resultado.pagina(), resultado.total(), resultado.hayMas(),
                resultado.comunicados().stream().map(this::respuesta).toList());
    }

    @Operation(summary = "Un comunicado")
    @GetMapping("/{identificador}")
    ComunicadoResponse detalle(@AuthenticationPrincipal SocioAutenticado socio, @PathVariable String identificador) {
        return respuesta(comunicados.detalle(socio.sedeId(), identificador));
    }

    private ComunicadoResponse respuesta(Comunicado comunicado) {
        return new ComunicadoResponse(
                ComunicadoService.identificador(comunicado),
                comunicado.getTitulo(),
                comunicado.getMensaje(),
                comunicado.getTipo(),
                comunicado.tipoTexto(),
                archivos.url("comunicados", comunicado.getFoto()),
                comunicado.getFechaPublicacion() == null ? null
                        : comunicado.getFechaPublicacion().truncatedTo(ChronoUnit.SECONDS).toString(),
                comunicados.fechaTexto(comunicado),
                comunicado.getSedeId() == null);
    }
}
