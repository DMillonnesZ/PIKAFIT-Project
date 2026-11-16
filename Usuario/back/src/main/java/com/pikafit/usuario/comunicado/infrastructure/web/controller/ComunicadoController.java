package com.pikafit.usuario.comunicado.infrastructure.web.controller;

import com.pikafit.usuario.comunicado.application.dto.PaginaComunicados;
import com.pikafit.usuario.comunicado.application.service.ComunicadoService;
import com.pikafit.usuario.comunicado.infrastructure.web.dto.response.ComunicadoResponse;
import com.pikafit.usuario.comunicado.infrastructure.web.dto.response.ComunicadosResponse;
import com.pikafit.usuario.comunicado.infrastructure.web.mapper.ComunicadoWebMapper;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Comunicados", description = "Avisos, promociones y eventos del gimnasio")
@RestController
@RequestMapping("/api/v1/comunicados")
public class ComunicadoController {

    private final ComunicadoService comunicados;
    private final ComunicadoWebMapper mapper;

    ComunicadoController(ComunicadoService comunicados, ComunicadoWebMapper mapper) {
        this.comunicados = comunicados;
        this.mapper = mapper;
    }

    @Operation(summary = "Comunicados para mí", description = "De todas las sedes y de la mía, del más reciente al "
            + "más antiguo, de 20 en 20.")
    @GetMapping
    ComunicadosResponse listar(@AuthenticationPrincipal SocioAutenticado socio,
                               @RequestParam(defaultValue = "1") int pagina) {
        PaginaComunicados resultado = comunicados.listar(socio.sedeId(), pagina);
        return new ComunicadosResponse(resultado.pagina(), resultado.total(), resultado.hayMas(),
                resultado.comunicados().stream().map(mapper::respuesta).toList());
    }

    @Operation(summary = "Un comunicado")
    @GetMapping("/{identificador}")
    ComunicadoResponse detalle(@AuthenticationPrincipal SocioAutenticado socio, @PathVariable String identificador) {
        return mapper.respuesta(comunicados.detalle(socio.sedeId(), identificador));
    }
}
