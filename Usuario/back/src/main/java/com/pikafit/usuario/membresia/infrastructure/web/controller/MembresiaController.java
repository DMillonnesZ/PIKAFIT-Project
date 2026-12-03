package com.pikafit.usuario.membresia.infrastructure.web.controller;

import com.pikafit.usuario.membresia.api.MembresiaActual;
import com.pikafit.usuario.membresia.application.service.MembresiaService;
import com.pikafit.usuario.membresia.infrastructure.web.dto.response.MembresiaResponse;
import com.pikafit.usuario.membresia.infrastructure.web.mapper.MembresiaWebMapper;
import com.pikafit.usuario.shared.exception.NoEncontradoException;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.web.RutasApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Membresía", description = "Plan actual del socio y su historial")
@RestController
@RequestMapping(RutasApi.MEMBRESIA)
public class MembresiaController {

    private final MembresiaService membresias;
    private final MembresiaWebMapper mapper;

    MembresiaController(MembresiaService membresias, MembresiaWebMapper mapper) {
        this.membresias = membresias;
        this.mapper = mapper;
    }

    @Operation(summary = "Mi membresía", description = "Estado del plan actual y los planes que tomó antes.")
    @GetMapping
    MembresiaResponse ver(@AuthenticationPrincipal SocioAutenticado socio) {
        MembresiaActual actual = membresias.actual(socio.socioId())
                .orElseThrow(() -> new NoEncontradoException("No encontramos tu membresía."));
        return mapper.respuesta(actual, membresias.historial(socio.socioId()));
    }
}
