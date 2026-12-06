package com.pikafit.usuario.inicio.infrastructure.web.controller;

import com.pikafit.usuario.inicio.application.service.InicioService;
import com.pikafit.usuario.inicio.infrastructure.web.mapper.InicioWebMapper;
import com.pikafit.usuario.inicio.infrastructure.web.dto.response.InicioResponse;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.web.RutasApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Inicio", description = "Pantalla principal de la app")
@RestController
@RequestMapping(RutasApi.INICIO)
public class InicioController {

    private final InicioService inicio;
    private final InicioWebMapper mapper;

    InicioController(InicioService inicio, InicioWebMapper mapper) {
        this.inicio = inicio;
        this.mapper = mapper;
    }

    @Operation(summary = "Inicio", description = "Saludo, membresía, mi sede, mis resultados y los últimos "
            + "comunicados en una sola petición.")
    @GetMapping
    InicioResponse ver(@AuthenticationPrincipal SocioAutenticado socio) {
        return mapper.respuesta(inicio.de(socio.socioId()));
    }
}
