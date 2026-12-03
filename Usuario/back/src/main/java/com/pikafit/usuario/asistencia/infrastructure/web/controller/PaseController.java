package com.pikafit.usuario.asistencia.infrastructure.web.controller;

import com.pikafit.usuario.asistencia.application.service.PaseService;
import com.pikafit.usuario.asistencia.infrastructure.web.dto.response.PaseResponse;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.web.RutasApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Asistencia", description = "Pase QR para registrar la asistencia en la sede")
@RestController
@RequestMapping(RutasApi.PASE)
public class PaseController {

    private final PaseService pases;

    PaseController(PaseService pases) {
        this.pases = pases;
    }

    @Operation(summary = "Generar mi pase", description = "QR de un solo uso que dura 60 segundos; el anterior deja "
            + "de servir. La app dibuja el texto \"qr\" y pide otro al vencer.")
    @PostMapping
    PaseResponse generar(@AuthenticationPrincipal SocioAutenticado socio) {
        return PaseResponse.de(pases.generar(socio.socioId()));
    }
}
