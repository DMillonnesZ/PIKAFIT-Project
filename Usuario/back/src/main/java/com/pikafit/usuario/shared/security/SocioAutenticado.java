package com.pikafit.usuario.shared.security;

/**
 * Quién hace la petición. Los controladores lo reciben con @AuthenticationPrincipal y nunca leen el id del socio
 * desde la URL o el cuerpo: así un socio solo puede ver y cambiar lo suyo.
 */
public record SocioAutenticado(String socioId, String cuentaId) {
}
