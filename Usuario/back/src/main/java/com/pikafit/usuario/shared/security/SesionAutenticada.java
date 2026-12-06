package com.pikafit.usuario.shared.security;

import java.util.List;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;

/** Sesión ya validada: el principal es el socio, no el JWT. */
class SesionAutenticada extends AbstractAuthenticationToken {

    private final transient SocioAutenticado socio;
    private final transient Jwt token;

    SesionAutenticada(SocioAutenticado socio, Jwt token) {
        super(List.of());
        this.socio = socio;
        this.token = token;
        setAuthenticated(true);
    }

    @Override
    public Object getPrincipal() {
        return socio;
    }

    @Override
    public Object getCredentials() {
        return token;
    }
}
