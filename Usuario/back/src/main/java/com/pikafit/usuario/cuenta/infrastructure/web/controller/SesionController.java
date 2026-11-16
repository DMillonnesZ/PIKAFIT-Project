package com.pikafit.usuario.cuenta.infrastructure.web.controller;

import com.pikafit.usuario.cuenta.application.service.EstadoSesionService;
import com.pikafit.usuario.cuenta.infrastructure.web.dto.response.AuthResponses;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Sesión", description = "Estado de la sesión y pendientes antes de entrar al inicio")
@RestController
@RequestMapping("/api/v1/sesion")
public class SesionController {

    private final EstadoSesionService estados;

    SesionController(EstadoSesionService estados) {
        this.estados = estados;
    }

    @Operation(summary = "Quién soy y qué me falta hacer (pendientes)")
    @GetMapping
    AuthResponses.EstadoSesion estado(@AuthenticationPrincipal SocioAutenticado socio) {
        return AuthResponses.EstadoSesion.de(estados.estado(socio.cuentaId()));
    }

    @Operation(summary = "Aceptar una nueva versión de los términos y condiciones")
    @PostMapping("/terminos")
    AuthResponses.EstadoSesion aceptarTerminos(@AuthenticationPrincipal SocioAutenticado socio,
                                               @Valid @RequestBody AceptarTerminos peticion) {
        return AuthResponses.EstadoSesion.de(estados.aceptarTerminos(socio.cuentaId(), peticion.version()));
    }

    record AceptarTerminos(@NotNull(message = "Indica la versión de los términos que aceptas.") Integer version) {
    }
}
