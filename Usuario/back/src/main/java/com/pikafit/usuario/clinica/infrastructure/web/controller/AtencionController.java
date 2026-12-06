package com.pikafit.usuario.clinica.infrastructure.web.controller;

import com.pikafit.usuario.clinica.application.service.AtencionService;
import com.pikafit.usuario.clinica.infrastructure.web.dto.request.EscaneoAtencionRequest;
import com.pikafit.usuario.clinica.infrastructure.web.dto.response.AtencionResponse;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.web.RutasApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Atención en clínica", description = "Pedir la atención, ir a la clínica y escanear el QR de recepción")
@RestController
public class AtencionController {

    private final AtencionService atenciones;

    AtencionController(AtencionService atenciones) {
        this.atenciones = atenciones;
    }

    @Operation(summary = "Pedir atención en una clínica",
            description = "Vale hasta el final del día y reemplaza la que tuviera pendiente. Necesita la membresía "
                    + "en curso.")
    @PostMapping(RutasApi.CLINICAS + "/{identificador}/atencion")
    @ResponseStatus(HttpStatus.CREATED)
    AtencionResponse solicitar(@AuthenticationPrincipal SocioAutenticado socio, @PathVariable String identificador) {
        return AtencionResponse.de(atenciones.solicitar(socio.socioId(), identificador));
    }

    @Operation(summary = "Mi atención pendiente",
            description = "204 si no tiene una pendiente hoy. Con la ubicación del celular dice si ya llegó a la "
                    + "clínica (en_la_clinica).")
    @GetMapping(RutasApi.ATENCION)
    ResponseEntity<AtencionResponse> actual(
            @AuthenticationPrincipal SocioAutenticado socio,
            @Parameter(description = "Latitud del celular") @RequestParam(required = false) Double latitud,
            @Parameter(description = "Longitud del celular") @RequestParam(required = false) Double longitud) {
        return atenciones.actual(socio.socioId(), latitud, longitud).map(AtencionResponse::de)
                .map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @Operation(summary = "Cancelar mi atención pendiente")
    @DeleteMapping(RutasApi.ATENCION)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancelar(@AuthenticationPrincipal SocioAutenticado socio) {
        atenciones.cancelar(socio.socioId());
    }

    @Operation(summary = "Escanear el QR de la recepción",
            description = "Con el texto del QR (pikafit:atencion:<token>) que genera la recepción de la clínica.")
    @PostMapping(RutasApi.ATENCION + "/escaneo")
    AtencionResponse escanear(@AuthenticationPrincipal SocioAutenticado socio,
                              @Valid @RequestBody EscaneoAtencionRequest peticion) {
        return AtencionResponse.de(atenciones.escanear(socio.socioId(), peticion.qr()));
    }
}
