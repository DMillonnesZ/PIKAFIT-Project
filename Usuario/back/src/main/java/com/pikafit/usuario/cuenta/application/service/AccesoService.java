package com.pikafit.usuario.cuenta.application.service;

import com.pikafit.usuario.cuenta.application.config.PropiedadesCuenta;
import com.pikafit.usuario.cuenta.application.dto.SesionEmitida;
import com.pikafit.usuario.cuenta.application.exception.ErroresCuenta;
import com.pikafit.usuario.cuenta.application.port.VerificadorGoogle;
import com.pikafit.usuario.cuenta.domain.model.CuentaSocio;
import com.pikafit.usuario.cuenta.domain.repository.CuentaSocioRepository;
import com.pikafit.usuario.shared.exception.CuentaInactivaException;
import com.pikafit.usuario.socio.api.SocioConsulta;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Inicio de sesión con correo y contraseña, o con Google cuando la cuenta ya está activada. Tras varios intentos
 * fallidos la cuenta se bloquea unos minutos.
 */
@Service
public class AccesoService {

    private static final Logger SEGURIDAD = LoggerFactory.getLogger("seguridad");

    private final CuentaSocioRepository cuentas;
    private final CuentasPorCorreo porCorreo;
    private final SocioConsulta socios;
    private final PasswordEncoder contrasenas;
    private final SesionService sesiones;
    private final VerificadorGoogle google;
    private final PropiedadesCuenta propiedades;
    private final Clock reloj;
    // Hash de relleno: si el correo no existe se compara igual, para tardar lo mismo y no revelar nada
    private final String hashRelleno;

    AccesoService(CuentaSocioRepository cuentas, CuentasPorCorreo porCorreo, SocioConsulta socios, PasswordEncoder contrasenas,
                  SesionService sesiones, VerificadorGoogle google, PropiedadesCuenta propiedades, Clock reloj) {
        this.cuentas = cuentas;
        this.porCorreo = porCorreo;
        this.socios = socios;
        this.contrasenas = contrasenas;
        this.sesiones = sesiones;
        this.google = google;
        this.propiedades = propiedades;
        this.reloj = reloj;
        this.hashRelleno = contrasenas.encode("relleno-para-correos-inexistentes");
    }

    public SesionEmitida entrar(String correo, String contrasena) {
        Instant ahora = Instant.now(reloj);
        Optional<CuentaSocio> encontrada = porCorreo.buscar(correo);
        if (encontrada.isEmpty()) {
            contrasenas.matches(contrasena == null ? "" : contrasena, hashRelleno);
            throw new ErroresCuenta.CredencialesInvalidas();
        }
        CuentaSocio cuenta = encontrada.get();
        if (!cuenta.activa()) {
            throw new ErroresCuenta.CuentaNoActivada();
        }
        if (cuenta.bloqueada(ahora)) {
            SEGURIDAD.warn("Inicio de sesión rechazado: cuenta bloqueada temporalmente (cuenta {})", cuenta.getId());
            throw bloqueada();
        }
        if (!contrasenas.matches(contrasena, cuenta.getContrasenaHash())) {
            cuenta.accesoFallido(propiedades.intentosAcceso(), propiedades.bloqueo(), ahora);
            cuentas.guardar(cuenta);
            if (cuenta.bloqueada(ahora)) {
                SEGURIDAD.warn("Cuenta {} bloqueada {} minutos por {} intentos fallidos seguidos", cuenta.getId(),
                        propiedades.bloqueo().toMinutes(), propiedades.intentosAcceso());
                throw bloqueada();
            }
            SEGURIDAD.info("Inicio de sesión fallido: contraseña incorrecta (cuenta {})", cuenta.getId());
            throw new ErroresCuenta.CredencialesInvalidas();
        }
        return abrir(cuenta, ahora);
    }

    /** Solo para cuentas ya activadas: la primera vez se vincula su cuenta de Google con el mismo correo. */
    public SesionEmitida entrarConGoogle(String idToken) {
        Instant ahora = Instant.now(reloj);
        VerificadorGoogle.IdentidadGoogle identidad = google.verificar(idToken);
        CuentaSocio cuenta = cuentas.porGoogle(identidad.sub())
                .or(() -> porCorreo.buscar(identidad.correo()))
                .orElseThrow(ErroresCuenta.NoRegistrado::new);
        if (!cuenta.activa()) {
            throw new ErroresCuenta.CuentaNoActivada();
        }
        if (cuenta.getGoogleSub() == null) {
            cuenta.vincularGoogle(identidad.sub(), ahora);
        } else if (!cuenta.getGoogleSub().equals(identidad.sub())) {
            throw new ErroresCuenta.GoogleInvalido();
        }
        return abrir(cuenta, ahora);
    }

    private SesionEmitida abrir(CuentaSocio cuenta, Instant ahora) {
        boolean activo = socios.porId(cuenta.getSocioId()).map(socio -> socio.activo()).orElse(false);
        if (!activo) {
            throw new CuentaInactivaException();
        }
        cuenta.accesoCorrecto(ahora);
        return sesiones.abrir(cuentas.guardar(cuenta));
    }

    private static ErroresCuenta.IntentosAgotados bloqueada() {
        return new ErroresCuenta.IntentosAgotados(
                "Por seguridad bloqueamos el acceso unos minutos. Espera e inténtalo de nuevo, o restablece tu "
                + "contraseña.");
    }
}
