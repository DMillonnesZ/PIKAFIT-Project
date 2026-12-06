package com.pikafit.usuario.shared.security;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Firma y duración de los tokens. El secreto llega por la variable USUARIO_JWT_SECRET y debe tener al menos
 * 32 caracteres (HS256). Es distinto del secreto del panel: un token de un back no sirve en el otro.
 */
@Validated
@ConfigurationProperties("app.jwt")
public record PropiedadesJwt(
        @NotBlank @Size(min = 32, message = "El secreto JWT debe tener al menos 32 caracteres.") String secreto,
        @Min(1) int accesoMinutos,
        @Min(1) int renovacionDias,
        @Min(1) int autorizacionMinutos) {
}
