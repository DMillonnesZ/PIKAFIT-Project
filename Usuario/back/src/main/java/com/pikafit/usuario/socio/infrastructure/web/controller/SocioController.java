package com.pikafit.usuario.socio.infrastructure.web.controller;

import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.socio.application.service.PerfilService;
import com.pikafit.usuario.socio.infrastructure.web.dto.request.ActualizarPerfilRequest;
import com.pikafit.usuario.socio.infrastructure.web.dto.response.PerfilResponse;
import com.pikafit.usuario.socio.infrastructure.web.mapper.PerfilMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Perfil", description = "Datos del socio que inició sesión")
@RestController
@RequestMapping("/api/v1/socios/yo")
public class SocioController {

    private final PerfilService perfiles;
    private final PerfilMapper mapper;

    SocioController(PerfilService perfiles, PerfilMapper mapper) {
        this.perfiles = perfiles;
        this.mapper = mapper;
    }

    @Operation(summary = "Ver mi perfil")
    @GetMapping
    PerfilResponse ver(@AuthenticationPrincipal SocioAutenticado socio) {
        return mapper.respuesta(perfiles.obtener(socio.socioId()));
    }

    @Operation(summary = "Cambiar mis nombres, apellidos o teléfono", description = "El correo no se puede cambiar.")
    @PatchMapping
    PerfilResponse actualizar(@AuthenticationPrincipal SocioAutenticado socio,
                              @Valid @RequestBody ActualizarPerfilRequest peticion) {
        return mapper.respuesta(perfiles.actualizar(socio.socioId(), mapper.cambios(peticion)));
    }
}
