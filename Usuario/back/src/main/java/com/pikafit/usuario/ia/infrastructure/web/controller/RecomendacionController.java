package com.pikafit.usuario.ia.infrastructure.web.controller;

import com.pikafit.usuario.ia.application.service.RecomendacionService;
import com.pikafit.usuario.ia.infrastructure.web.dto.request.RecomendacionRequest;
import com.pikafit.usuario.ia.infrastructure.web.dto.response.RecomendacionResponse;
import com.pikafit.usuario.ia.infrastructure.web.mapper.RecomendacionWebMapper;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.web.RutasApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Rutina de hoy", description = "Rutinas recomendadas y restringidas según los resultados médicos (IA)")
@RestController
@RequestMapping(RutasApi.RECOMENDACION)
public class RecomendacionController {

    private final RecomendacionService recomendaciones;
    private final RecomendacionWebMapper mapper;

    RecomendacionController(RecomendacionService recomendaciones, RecomendacionWebMapper mapper) {
        this.recomendaciones = recomendaciones;
        this.mapper = mapper;
    }

    @Operation(summary = "Mi último análisis", description = "Sin llamar a la IA. desactualizada: cambió sus resultados.")
    @GetMapping
    RecomendacionResponse consultar(@AuthenticationPrincipal SocioAutenticado socio) {
        return mapper.respuesta(recomendaciones.consultar(socio.socioId(), socio.sedeId()));
    }

    @Operation(summary = "Analizar mis resultados con IA", description = "Lee sus PDF más recientes y clasifica las "
            + "rutinas de su sede: hasta 3 recomendadas y las que podrían afectar su salud, cada una con su motivo. "
            + "Puede tardar hasta un minuto.")
    @PostMapping
    RecomendacionResponse analizar(@AuthenticationPrincipal SocioAutenticado socio,
                                   @Valid @RequestBody(required = false) RecomendacionRequest peticion) {
        String objetivo = peticion == null ? null : peticion.objetivo();
        return mapper.respuesta(recomendaciones.analizar(socio.socioId(), socio.sedeId(), objetivo));
    }
}
