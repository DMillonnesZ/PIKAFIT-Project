package com.pikafit.usuario.plan.infrastructure.web.controller;

import com.pikafit.usuario.plan.application.service.PlanService;
import com.pikafit.usuario.plan.infrastructure.web.dto.response.PlanResponse;
import com.pikafit.usuario.plan.infrastructure.web.mapper.PlanWebMapper;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.web.RutasApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Planes", description = "Planes de membresía que ofrece el gimnasio")
@RestController
@RequestMapping(RutasApi.PLANES)
public class PlanController {

    private final PlanService planes;
    private final PlanWebMapper mapper;

    PlanController(PlanService planes, PlanWebMapper mapper) {
        this.planes = planes;
        this.mapper = mapper;
    }

    @Operation(summary = "Planes vigentes", description = "Del más corto al más largo; es_mi_plan marca el del socio.")
    @GetMapping
    List<PlanResponse> listar(@AuthenticationPrincipal SocioAutenticado socio) {
        return planes.listar(socio.socioId()).stream().map(mapper::respuesta).toList();
    }
}
