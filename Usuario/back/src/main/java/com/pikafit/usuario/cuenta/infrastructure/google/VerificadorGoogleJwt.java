package com.pikafit.usuario.cuenta.infrastructure.google;

import com.pikafit.usuario.cuenta.application.ErroresCuenta;
import com.pikafit.usuario.cuenta.application.PropiedadesCuenta;
import com.pikafit.usuario.cuenta.application.VerificadorGoogle;
import com.pikafit.usuario.shared.exception.ServicioNoDisponibleException;
import java.util.List;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

/**
 * Valida el token de "Continuar con Google" con las llaves públicas de Google: firma, vencimiento, emisor, que sea
 * para nuestra app (audiencia = uno de nuestros IDs de cliente) y que Google haya verificado el correo.
 */
@Component
class VerificadorGoogleJwt implements VerificadorGoogle {

    private static final String LLAVES = "https://www.googleapis.com/oauth2/v3/certs";
    private static final List<String> EMISORES = List.of("accounts.google.com", "https://accounts.google.com");

    private final PropiedadesCuenta propiedades;
    private final NimbusJwtDecoder decodificador;

    VerificadorGoogleJwt(PropiedadesCuenta propiedades) {
        this.propiedades = propiedades;
        this.decodificador = NimbusJwtDecoder.withJwkSetUri(LLAVES).build();
        this.decodificador.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(), this::validarDatos));
    }

    @Override
    public IdentidadGoogle verificar(String idToken) {
        if (propiedades.googleClientIds().isEmpty()) {
            throw new ServicioNoDisponibleException("El inicio con Google aún no está disponible.");
        }
        try {
            Jwt jwt = decodificador.decode(idToken);
            return new IdentidadGoogle(jwt.getSubject(), jwt.getClaimAsString("email"));
        } catch (JwtException error) {
            throw new ErroresCuenta.GoogleInvalido();
        }
    }

    private OAuth2TokenValidatorResult validarDatos(Jwt jwt) {
        boolean emisor = EMISORES.contains(jwt.getClaimAsString("iss"));
        boolean audiencia = jwt.getAudience() != null
                && jwt.getAudience().stream().anyMatch(propiedades.googleClientIds()::contains);
        boolean correoVerificado = Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))
                && jwt.getClaimAsString("email") != null;
        return emisor && audiencia && correoVerificado
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
    }
}
