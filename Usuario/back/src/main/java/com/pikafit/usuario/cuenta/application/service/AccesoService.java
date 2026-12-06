package com.pikafit.usuario.cuenta.application.service;

import com.pikafit.usuario.cuenta.application.dto.SesionEmitida;
import com.pikafit.usuario.cuenta.application.exception.ErroresCuenta;
import com.pikafit.usuario.cuenta.application.port.VerificadorGoogle;
import com.pikafit.usuario.cuenta.domain.model.CuentaSocio;
import com.pikafit.usuario.cuenta.domain.repository.CuentaSocioRepository;
import com.pikafit.usuario.shared.exception.CuentaInactivaException;
import com.pikafit.usuario.shared.security.EventosSeguridad;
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
 * fallidos el correo se bloquea unos minutos desde esa IP, o en todas si los fallos vienen de muchas (BloqueoAcceso).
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
    private final BloqueoAcceso bloqueo;
    private final Clock reloj;
    // Hash de relleno: si el correo no existe se compara igual, para tardar lo mismo y no revelar nada
    private final String hashRelleno;

    AccesoService(CuentaSocioRepository cuentas, CuentasPorCorreo porCorreo, SocioConsulta socios, PasswordEncoder contrasenas,
                  SesionService sesiones, VerificadorGoogle google, BloqueoAcceso bloqueo, Clock reloj) {
        this.cuentas = cuentas;
        this.porCorreo = porCorreo;
        this.socios = socios;
        this.contrasenas = contrasenas;
        this.sesiones = sesiones;
        this.google = google;
        this.bloqueo = bloqueo;
        this.reloj = reloj;
        this.hashRelleno = contrasenas.encode("relleno-para-correos-inexistentes");
    }

    /**
     * Correo y contraseña. Correo sin cuenta, cuenta sin activar y contraseña equivocada responden lo mismo y tardan
     * lo mismo (CREDENCIALES_INVALIDAS) y suman al bloqueo temporal: la respuesta no revela qué correos existen.
     *
     * @param ip la del cliente (detrás de Nginx, la real con USUARIO_CABECERAS_PROXY=native)
     */
    public SesionEmitida entrar(String correo, String contrasena, String ip) {
        Instant ahora = Instant.now(reloj);
        String clave = CuentasPorCorreo.normalizar(correo);
        BloqueoAcceso.Registros registros = bloqueo.comprobar(clave, ip, ahora);
        Optional<CuentaSocio> encontrada = porCorreo.buscar(clave).filter(CuentaSocio::activa);
        if (encontrada.isEmpty()) {
            // Sin cuenta activa no hay contraseña: se compara con una de relleno para tardar lo mismo
            contrasenas.matches(contrasena == null ? "" : contrasena, hashRelleno);
            SEGURIDAD.info("Inicio de sesión fallido: correo sin cuenta activa en la app ({})",
                    EventosSeguridad.enmascarar(clave));
            throw bloqueo.fallo(registros, ahora);
        }
        CuentaSocio cuenta = encontrada.get();
        if (!contrasenas.matches(contrasena, cuenta.getContrasenaHash())) {
            SEGURIDAD.info("Inicio de sesión fallido: contraseña incorrecta (cuenta {})", cuenta.getId());
            throw bloqueo.fallo(registros, ahora);
        }
        if (registros.hayFallos()) {
            bloqueo.levantar(clave);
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
        // Sin activar, o activada con un correo que el panel ya cambió: debe activarla (de nuevo)
        String correoSocio = socios.porId(cuenta.getSocioId()).map(socio -> socio.correo()).orElse(null);
        if (!cuenta.usable(correoSocio)) {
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
}
