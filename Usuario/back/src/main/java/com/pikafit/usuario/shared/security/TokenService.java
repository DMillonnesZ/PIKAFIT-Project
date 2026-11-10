package com.pikafit.usuario.shared.security;

import com.pikafit.usuario.shared.exception.DatosInvalidosException;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;

/**
 * Emite y lee los tokens firmados del socio:
 * - acceso: va en cada petición (Authorization: Bearer), dura minutos.
 * - autorización: permiso corto para un solo paso (crear la contraseña después de verificar el código).
 * El token de renovación no es un JWT: es un valor al azar que se guarda en la base y se puede revocar.
 */
@Service
public class TokenService {

    static final String EMISOR = "pikafit-usuario";
    static final String TIPO = "tipo";
    static final String ACCESO = "acceso";
    static final String AUTORIZACION = "autorizacion";
    static final String CUENTA = "cid";
    static final String VERSION = "ver";
    static final String PROPOSITO = "proposito";

    private static final String MENSAJE_AUTORIZACION =
            "La autorización venció o no es válida. Vuelve a ingresar el código que te enviamos.";

    private final JwtEncoder codificador;
    private final JwtDecoder decodificador;
    private final PropiedadesJwt propiedades;
    private final Clock reloj;

    public TokenService(JwtEncoder codificador, JwtDecoder decodificador, PropiedadesJwt propiedades, Clock reloj) {
        this.codificador = codificador;
        this.decodificador = decodificador;
        this.propiedades = propiedades;
        this.reloj = reloj;
    }

    public TokenEmitido emitirAcceso(String socioId, String cuentaId, int versionSesion) {
        Instant ahora = Instant.now(reloj);
        Instant expira = ahora.plus(propiedades.accesoMinutos(), ChronoUnit.MINUTES);
        JwtClaimsSet datos = JwtClaimsSet.builder()
                .issuer(EMISOR)
                .subject(socioId)
                .issuedAt(ahora)
                .expiresAt(expira)
                .claim(TIPO, ACCESO)
                .claim(CUENTA, cuentaId)
                .claim(VERSION, versionSesion)
                .build();
        return new TokenEmitido(firmar(datos), expira);
    }

    public String emitirAutorizacion(String cuentaId, String proposito) {
        Instant ahora = Instant.now(reloj);
        JwtClaimsSet datos = JwtClaimsSet.builder()
                .issuer(EMISOR)
                .subject(cuentaId)
                .issuedAt(ahora)
                .expiresAt(ahora.plus(propiedades.autorizacionMinutos(), ChronoUnit.MINUTES))
                .claim(TIPO, AUTORIZACION)
                .claim(PROPOSITO, proposito)
                .build();
        return firmar(datos);
    }

    /** Devuelve la cuenta de una autorización vigente para ese propósito; si no, error bajo el campo autorizacion. */
    public String leerAutorizacion(String token, String proposito) {
        try {
            Jwt jwt = decodificador.decode(token);
            if (AUTORIZACION.equals(jwt.getClaimAsString(TIPO)) && proposito.equals(jwt.getClaimAsString(PROPOSITO))) {
                return jwt.getSubject();
            }
        } catch (JwtException error) {
            // vencida, alterada o con otra firma: mismo mensaje
        }
        throw new DatosInvalidosException("autorizacion", MENSAJE_AUTORIZACION);
    }

    private String firmar(JwtClaimsSet datos) {
        JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).build();
        return codificador.encode(JwtEncoderParameters.from(cabecera, datos)).getTokenValue();
    }

    public record TokenEmitido(String token, Instant expira) {
    }
}
