package com.pikafit.usuario.socio.infrastructure.web.controller;

import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.web.RutasApi;
import com.pikafit.usuario.socio.application.service.PerfilService;
import com.pikafit.usuario.socio.infrastructure.web.dto.request.ActualizarPerfilRequest;
import com.pikafit.usuario.socio.infrastructure.web.dto.response.PerfilResponse;
import com.pikafit.usuario.socio.infrastructure.web.mapper.PerfilMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.IOException;
import java.io.UncheckedIOException;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Perfil", description = "Datos del socio que inició sesión")
@RestController
@RequestMapping(RutasApi.SOCIO)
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

    @Operation(summary = "Guardar mi perfil", description = "El formulario completo: teléfono, fecha de nacimiento, "
            + "peso, altura, objetivo y alergias (un dato vacío se quita). Nombres, correo, sede y membresía los maneja "
            + "el panel.")
    @PatchMapping
    PerfilResponse actualizar(@AuthenticationPrincipal SocioAutenticado socio,
                              @Valid @RequestBody ActualizarPerfilRequest peticion) {
        return mapper.respuesta(perfiles.actualizar(socio.socioId(), mapper.cambios(peticion)));
    }

    @Operation(summary = "Cambiar mi foto", description = "multipart/form-data: \"foto\" (JPG, PNG o WebP de hasta 1 MB).")
    @PostMapping(path = "/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    PerfilResponse cambiarFoto(@AuthenticationPrincipal SocioAutenticado socio, @RequestPart("foto") MultipartFile foto) {
        try {
            return mapper.respuesta(perfiles.cambiarFoto(socio.socioId(), foto.getBytes()));
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    @Operation(summary = "Quitar mi foto")
    @DeleteMapping("/foto")
    PerfilResponse quitarFoto(@AuthenticationPrincipal SocioAutenticado socio) {
        return mapper.respuesta(perfiles.cambiarFoto(socio.socioId(), null));
    }
}
