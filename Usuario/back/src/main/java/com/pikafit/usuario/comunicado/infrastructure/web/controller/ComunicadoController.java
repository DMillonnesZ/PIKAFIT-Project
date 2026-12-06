package com.pikafit.usuario.comunicado.infrastructure.web.controller;

import com.pikafit.usuario.comunicado.application.dto.AvisosComunicados;
import com.pikafit.usuario.comunicado.application.dto.PaginaComunicados;
import com.pikafit.usuario.comunicado.application.service.ComunicadoService;
import com.pikafit.usuario.comunicado.infrastructure.web.dto.response.AvisosResponse;
import com.pikafit.usuario.comunicado.infrastructure.web.dto.response.ComunicadoResponse;
import com.pikafit.usuario.comunicado.infrastructure.web.dto.response.ComunicadosResponse;
import com.pikafit.usuario.comunicado.infrastructure.web.dto.response.NoLeidosResponse;
import com.pikafit.usuario.comunicado.infrastructure.web.mapper.ComunicadoWebMapper;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.web.RutasApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Comunicados", description = "Avisos, promociones y eventos del gimnasio")
@RestController
@RequestMapping(RutasApi.COMUNICADOS)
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

    @Operation(summary = "Comunicados para avisar en este equipo", description = "Los publicados con \"Avisar al "
            + "celular\" después de desde (el revisado_en de la consulta anterior), para mostrarlos como "
            + "notificación del sistema. Sin desde, solo devuelve el punto de partida.")
    @GetMapping("/avisos")
    AvisosResponse avisos(@AuthenticationPrincipal SocioAutenticado socio,
                          @RequestParam(required = false) Instant desde) {
        AvisosComunicados nuevos = comunicados.avisos(socio.sedeId(), desde);
        return new AvisosResponse(nuevos.comunicados().stream().map(mapper::respuesta).toList(),
                nuevos.revisadoEn().toString());
    }

    @Operation(summary = "Cuántos no he visto", description = "Los publicados para mí desde que abrí mis comunicados "
            + "por última vez (como máximo de los últimos 30 días).")
    @GetMapping("/no-leidos")
    NoLeidosResponse noLeidos(@AuthenticationPrincipal SocioAutenticado socio) {
        return new NoLeidosResponse(comunicados.noLeidos(socio.socioId(), socio.sedeId()));
    }

    @Operation(summary = "Marcar todos como vistos", description = "Al abrir mis comunicados: el número vuelve a 0.")
    @PostMapping("/vistos")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void marcarVistos(@AuthenticationPrincipal SocioAutenticado socio) {
        comunicados.marcarVistos(socio.socioId());
    }

    @Operation(summary = "Un comunicado")
    @GetMapping("/{identificador}")
    ComunicadoResponse detalle(@AuthenticationPrincipal SocioAutenticado socio, @PathVariable String identificador) {
        return mapper.respuesta(comunicados.detalle(socio.sedeId(), identificador));
    }
}
