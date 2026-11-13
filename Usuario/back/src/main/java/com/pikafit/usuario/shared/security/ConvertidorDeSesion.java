package com.pikafit.usuario.shared.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

/**
 * Convierte un token de acceso firmado en el socio autenticado. Rechaza tokens de otro tipo (una autorización de
 * un solo paso no sirve como sesión) y consulta en la base si la sesión sigue vigente.
 */
@Component
class ConvertidorDeSesion implements Converter<Jwt, AbstractAuthenticationToken> {

    private final ValidadorDeSesion validador;

    ConvertidorDeSesion(ValidadorDeSesion validador) {
        this.validador = validador;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        String cuentaId = jwt.getClaimAsString(TokenService.CUENTA);
        Object version = jwt.getClaim(TokenService.VERSION);
        if (!TokenService.ACCESO.equals(jwt.getClaimAsString(TokenService.TIPO)) || cuentaId == null
                || !(version instanceof Number numero)) {
            throw new InvalidBearerTokenException("No es un token de acceso");
        }
        ValidadorDeSesion.Validacion validacion = validador.validar(cuentaId, numero.intValue());
        switch (validacion.estado()) {
            case INVALIDA -> throw new InvalidBearerTokenException("Sesión cerrada");
            case CUENTA_INACTIVA -> throw new CuentaDesactivadaException();
            case VALIDA -> {
                // continúa
            }
        }
        return new SesionAutenticada(new SocioAutenticado(jwt.getSubject(), cuentaId, validacion.sedeId()), jwt);
    }
}
