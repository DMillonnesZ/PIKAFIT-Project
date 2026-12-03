package com.pikafit.usuario.sede.infrastructure.web.controller;

import com.pikafit.usuario.sede.application.service.SedeService;
import com.pikafit.usuario.sede.infrastructure.web.dto.response.SedeResponse;
import com.pikafit.usuario.sede.infrastructure.web.mapper.SedeWebMapper;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.web.RutasApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Sedes", description = "Locales del gimnasio")
@RestController
@RequestMapping(RutasApi.SEDES)
public class SedeController {

    private final SedeService sedes;
    private final SedeWebMapper mapper;

    SedeController(SedeService sedes, SedeWebMapper mapper) {
        this.sedes = sedes;
        this.mapper = mapper;
    }

    @Operation(summary = "Sedes del gimnasio", description = "La sede del socio primero (es_mi_sede).")
    @GetMapping
    List<SedeResponse> listar(@AuthenticationPrincipal SocioAutenticado socio) {
        return sedes.listar(socio.sedeId()).stream().map(mapper::respuesta).toList();
    }
}
