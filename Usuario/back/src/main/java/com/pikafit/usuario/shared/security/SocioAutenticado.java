package com.pikafit.usuario.shared.security;

/**
 * Quién hace la petición. Los controladores lo reciben con @AuthenticationPrincipal y nunca leen el id del socio
 * desde la URL o el cuerpo: así un socio solo puede ver y cambiar lo suyo. sedeId es la sede que el panel le tiene
 * asignada en este momento (se lee en cada petición: si el panel lo cambia de sede, rige al instante).
 */
public record SocioAutenticado(String socioId, String cuentaId, String sedeId) {
}
