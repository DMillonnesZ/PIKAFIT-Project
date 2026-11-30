package com.pikafit.usuario.cuenta.application.service;

import com.pikafit.usuario.cuenta.application.dto.SesionEmitida;
import com.pikafit.usuario.cuenta.domain.model.CuentaSocio;
import com.pikafit.usuario.cuenta.domain.model.SesionSocio;
import com.pikafit.usuario.cuenta.domain.repository.CuentaSocioRepository;
import com.pikafit.usuario.cuenta.domain.repository.SesionSocioRepository;
import com.pikafit.usuario.shared.exception.CuentaInactivaException;
import com.pikafit.usuario.shared.exception.SesionInvalidaException;
import com.pikafit.usuario.shared.security.PropiedadesJwt;
import com.pikafit.usuario.shared.security.TokenService;
import com.pikafit.usuario.socio.api.SocioConsulta;
import com.pikafit.usuario.socio.api.SocioResumen;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Abre, renueva y cierra sesiones. El token de acceso dura minutos; el de renovación dura días, se guarda solo su
 * hash y cambia en cada renovación (si alguien usa uno ya usado, se cierran todas las sesiones de esa cuenta).
 */
@Service
public class SesionService {

    private static final Logger REGISTRO = LoggerFactory.getLogger(SesionService.class);

    private final SesionSocioRepository sesiones;
    private final CuentaSocioRepository cuentas;
    private final SocioConsulta socios;
    private final TokenService tokens;
    private final EstadoSesionService estados;
    private final PropiedadesJwt propiedadesJwt;
    private final Clock reloj;
    private final SecureRandom azar = new SecureRandom();

    SesionService(SesionSocioRepository sesiones, CuentaSocioRepository cuentas, SocioConsulta socios,
                  TokenService tokens, EstadoSesionService estados,
                  PropiedadesJwt propiedadesJwt, Clock reloj) {
        this.sesiones = sesiones;
        this.cuentas = cuentas;
        this.socios = socios;
        this.tokens = tokens;
        this.estados = estados;
        this.propiedadesJwt = propiedadesJwt;
        this.reloj = reloj;
    }

    SesionEmitida abrir(CuentaSocio cuenta) {
        Instant ahora = Instant.now(reloj);
        TokenService.TokenEmitido acceso = tokens.emitirAcceso(cuenta.getSocioId(),
                cuenta.getId(), cuenta.getVersionSesion());
        byte[] bytes = new byte[32];
        azar.nextBytes(bytes);
        String renovacion = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant expira = ahora.plus(Duration.ofDays(propiedadesJwt.renovacionDias()));
        sesiones.guardar(new SesionSocio(cuenta.getId(), huella(renovacion), ahora, expira));
        return new SesionEmitida(acceso.token(), acceso.expira(), renovacion, expira, estados.estado(cuenta));
    }

    public SesionEmitida renovar(String tokenRenovacion) {
        Instant ahora = Instant.now(reloj);
        SesionSocio sesion = sesiones.porTokenHash(huella(tokenRenovacion))
                .orElseThrow(SesionInvalidaException::new);
        if (sesion.getRevocadaEn() != null) {
            REGISTRO.warn("Se reusó un token de renovación ya usado: se cierran las sesiones de la cuenta {}",
                    sesion.getCuentaId());
            cerrarTodas(sesion.getCuentaId());
            throw new SesionInvalidaException();
        }
        if (!sesion.vigente(ahora)) {
            throw new SesionInvalidaException();
        }
        CuentaSocio cuenta = cuentas.porId(sesion.getCuentaId()).filter(CuentaSocio::activa)
                .orElseThrow(SesionInvalidaException::new);
        SocioResumen socio = socios.porId(cuenta.getSocioId()).orElseThrow(SesionInvalidaException::new);
        if (!cuenta.correoVigente(socio.correo())) {
            throw new SesionInvalidaException();  // el panel le cambió el correo: debe activar su cuenta de nuevo
        }
        if (!socio.activo()) {
            throw new CuentaInactivaException();
        }
        sesion.revocar(ahora);
        sesiones.guardar(sesion);
        return abrir(cuenta);
    }

    /** Cierra la sesión de ese token (salir en este celular). Si ya estaba cerrada no pasa nada. */
    public void cerrar(String tokenRenovacion) {
        sesiones.porTokenHash(huella(tokenRenovacion)).filter(sesion -> sesion.getRevocadaEn() == null)
                .ifPresent(sesion -> {
                    sesion.revocar(Instant.now(reloj));
                    sesiones.guardar(sesion);
                });
    }

    /** Cierra todas las sesiones de la cuenta (al cambiar la contraseña o si roban un token). */
    void cerrarTodas(String cuentaId) {
        sesiones.revocarTodas(cuentaId, Instant.now(reloj));
    }

    static String huella(String token) {
        try {
            byte[] resumen = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resumen);
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 no disponible", error);
        }
    }
}
