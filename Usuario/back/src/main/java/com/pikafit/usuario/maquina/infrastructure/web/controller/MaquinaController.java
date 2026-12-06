package com.pikafit.usuario.maquina.infrastructure.web.controller;

import com.pikafit.usuario.maquina.application.service.MaquinaService;
import com.pikafit.usuario.maquina.infrastructure.web.dto.response.MaquinaResponse;
import com.pikafit.usuario.maquina.infrastructure.web.dto.response.MaquinasResponse;
import com.pikafit.usuario.maquina.infrastructure.web.mapper.MaquinaWebMapper;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.web.RutasApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Máquinas", description = "Máquinas operativas de la sede del socio")
@RestController
@RequestMapping(RutasApi.MAQUINAS)
public class MaquinaController {

    private final MaquinaService maquinas;
    private final MaquinaWebMapper mapper;

    MaquinaController(MaquinaService maquinas, MaquinaWebMapper mapper) {
        this.maquinas = maquinas;
        this.mapper = mapper;
    }

    @Operation(summary = "Máquinas de mi sede", description = "Solo las operativas. Se pueden filtrar por categoría "
            + "o grupo muscular con el identificador que viene en categorias o grupos.")
    @GetMapping
    MaquinasResponse listar(@AuthenticationPrincipal SocioAutenticado socio,
                            @RequestParam(required = false) String categoria,
                            @RequestParam(required = false) String grupo) {
        return mapper.respuesta(maquinas.listar(socio.sedeId(), categoria, grupo));
    }

    @Operation(summary = "Máquina escaneada", description = "Con el texto del QR (pikafit:maquina:<token>).")
    @GetMapping("/qr")
    MaquinaResponse porQr(@AuthenticationPrincipal SocioAutenticado socio,
                          @Parameter(description = "Texto leído del QR") @RequestParam String codigo) {
        return mapper.respuesta(maquinas.porQr(socio.sedeId(), codigo));
    }
}
