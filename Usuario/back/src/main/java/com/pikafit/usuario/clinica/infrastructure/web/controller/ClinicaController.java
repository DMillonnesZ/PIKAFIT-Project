package com.pikafit.usuario.clinica.infrastructure.web.controller;

import com.pikafit.usuario.clinica.application.service.ClinicaService;
import com.pikafit.usuario.clinica.infrastructure.web.dto.response.ClinicasCercanasResponse;
import com.pikafit.usuario.clinica.infrastructure.web.dto.response.ComoLlegarResponse;
import com.pikafit.usuario.clinica.infrastructure.web.dto.response.DetalleClinicaResponse;
import com.pikafit.usuario.clinica.infrastructure.web.mapper.ClinicaMapper;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.web.RutasApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Clínicas", description = "Clínicas afiliadas donde el socio hace su chequeo general")
@RestController
@RequestMapping(RutasApi.CLINICAS)
public class ClinicaController {

    private final ClinicaService clinicas;
    private final ClinicaMapper mapper;

    ClinicaController(ClinicaService clinicas, ClinicaMapper mapper) {
        this.clinicas = clinicas;
        this.mapper = mapper;
    }

    @Operation(summary = "Clínicas cercanas",
            description = "Todas las clínicas disponibles, de la más cercana a la más lejana: con latitud y longitud "
                    + "del celular, desde esa ubicación; sin ellas, desde la sede del socio.")
    @GetMapping("/cercanas")
    ClinicasCercanasResponse cercanas(
            @AuthenticationPrincipal SocioAutenticado socio,
            @Parameter(description = "Latitud del celular, por ejemplo -12.1211") @RequestParam(required = false)
            Double latitud,
            @Parameter(description = "Longitud del celular, por ejemplo -77.0297") @RequestParam(required = false)
            Double longitud,
            @Parameter(description = "Nombre, distrito o dirección de la clínica (sin importar tildes)")
            @RequestParam(required = false) String buscar,
            @Parameter(description = "true: solo las que atienden en este momento según su horario")
            @RequestParam(name = "con_servicio", defaultValue = "false") boolean conServicio) {
        return mapper.respuesta(clinicas.cercanas(socio.socioId(), latitud, longitud, buscar, conServicio));
    }

    @Operation(summary = "Detalle de una clínica",
            description = "Horario, guía del chequeo general y ruta en Google Maps. Con la ubicación del celular "
                    + "incluye la distancia.")
    @GetMapping("/{identificador}")
    DetalleClinicaResponse detalle(
            @PathVariable String identificador,
            @RequestParam(required = false) Double latitud,
            @RequestParam(required = false) Double longitud) {
        return mapper.respuesta(clinicas.detalle(identificador, latitud, longitud));
    }

    @Operation(summary = "Cómo llegar a una clínica",
            description = "Desde la ubicación del celular (o, sin ella, desde la sede del socio): en auto y a pie "
                    + "con el tiempo aproximado, el trazo para el mapa y las indicaciones; en transporte público, el "
                    + "enlace a Google Maps. 409 si no hay desde dónde calcular o la clínica no tiene su punto.")
    @GetMapping("/{identificador}/ruta")
    ComoLlegarResponse ruta(
            @AuthenticationPrincipal SocioAutenticado socio,
            @PathVariable String identificador,
            @Parameter(description = "Latitud del celular") @RequestParam(required = false) Double latitud,
            @Parameter(description = "Longitud del celular") @RequestParam(required = false) Double longitud) {
        return mapper.respuesta(clinicas.comoLlegar(socio.socioId(), identificador, latitud, longitud));
    }
}
