package com.pikafit.usuario.ia.infrastructure.web.controller;

import com.pikafit.usuario.ia.application.service.CatalogoService;
import com.pikafit.usuario.ia.infrastructure.web.dto.response.CatalogoResponse;
import com.pikafit.usuario.ia.infrastructure.web.dto.response.RutinaDetalleResponse;
import com.pikafit.usuario.ia.infrastructure.web.mapper.RecomendacionWebMapper;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.web.RutasApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Rutinas", description = "Catálogo de rutinas de mi sede (lo arma el panel), marcado por el análisis con IA")
@RestController
@RequestMapping(RutasApi.RUTINAS)
public class RutinaController {

    private final CatalogoService catalogo;
    private final RecomendacionWebMapper mapper;

    RutinaController(CatalogoService catalogo, RecomendacionWebMapper mapper) {
        this.catalogo = catalogo;
        this.mapper = mapper;
    }

    @Operation(summary = "Rutinas de mi sede", description = "De la más nueva a la más antigua. Si ya analizó sus "
            + "resultados, las recomendadas traen estado y motivo; las que la IA restringe por su salud no vienen.")
    @GetMapping
    CatalogoResponse listar(@AuthenticationPrincipal SocioAutenticado socio) {
        return mapper.catalogo(catalogo.catalogo(socio.socioId(), socio.sedeId()));
    }

    @Operation(summary = "Una rutina con sus ejercicios", description = "404 si no es de su sede, se eliminó "
            + "o la IA la restringe por su salud.")
    @GetMapping("/{codigo}")
    RutinaDetalleResponse detalle(@AuthenticationPrincipal SocioAutenticado socio, @PathVariable String codigo) {
        return mapper.detalle(catalogo.rutina(socio.socioId(), socio.sedeId(), codigo));
    }
}
