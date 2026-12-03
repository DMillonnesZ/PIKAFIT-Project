package com.pikafit.usuario.cuenta.infrastructure.web.controller;

import com.pikafit.usuario.cuenta.application.service.CambioContrasenaService;
import com.pikafit.usuario.cuenta.application.service.EstadoSesionService;
import com.pikafit.usuario.cuenta.infrastructure.web.dto.response.AuthResponses;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.web.RutasApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Sesión", description = "Estado de la sesión, pendientes antes de entrar al inicio y cambio de contraseña")
@RestController
@RequestMapping(RutasApi.SESION)
public class SesionController {

    private final EstadoSesionService estados;
    private final CambioContrasenaService contrasenas;

    SesionController(EstadoSesionService estados, CambioContrasenaService contrasenas) {
        this.estados = estados;
        this.contrasenas = contrasenas;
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

    @Operation(summary = "Cambiar mi contraseña (con la actual)", description = "Cierra todas las sesiones y devuelve "
            + "una nueva para este dispositivo, así no tiene que volver a entrar.")
    @PostMapping("/contrasena")
    AuthResponses.Sesion cambiarContrasena(@AuthenticationPrincipal SocioAutenticado socio,
                                           @Valid @RequestBody CambioContrasena peticion) {
        return AuthResponses.Sesion.de(contrasenas.cambiar(socio.cuentaId(), peticion.actual(), peticion.nueva()));
    }

    record CambioContrasena(
            @NotBlank(message = "Ingresa tu contraseña actual.") @Size(max = 128) String actual,
            @NotBlank(message = "Ingresa tu nueva contraseña.") @Size(max = 128) String nueva) {
    }

    record AceptarTerminos(@NotNull(message = "Indica la versión de los términos que aceptas.") Integer version) {
    }
}
