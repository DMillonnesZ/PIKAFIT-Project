package com.pikafit.usuario.cuenta.application.service;

import com.pikafit.usuario.cuenta.application.dto.SesionEmitida;
import com.pikafit.usuario.cuenta.domain.model.CuentaSocio;
import com.pikafit.usuario.cuenta.domain.repository.CuentaSocioRepository;
import com.pikafit.usuario.cuenta.domain.service.ReglasContrasena;
import com.pikafit.usuario.shared.exception.DatosInvalidosException;
import com.pikafit.usuario.shared.exception.SesionInvalidaException;
import com.pikafit.usuario.socio.api.SocioConsulta;
import com.pikafit.usuario.socio.api.SocioResumen;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Cambiar la contraseña desde el perfil, con la sesión abierta: pide la actual. Cierra todas las sesiones (por si
 * alguien más la conocía) y abre una nueva en este dispositivo, así el socio no tiene que volver a entrar.
 */
@Service
public class CambioContrasenaService {

    private static final Logger SEGURIDAD = LoggerFactory.getLogger("seguridad");

    private final CuentaSocioRepository cuentas;
    private final SocioConsulta socios;
    private final PasswordEncoder contrasenas;
    private final SesionService sesiones;
    private final Clock reloj;

    CambioContrasenaService(CuentaSocioRepository cuentas, SocioConsulta socios, PasswordEncoder contrasenas,
                            SesionService sesiones, Clock reloj) {
        this.cuentas = cuentas;
        this.socios = socios;
        this.contrasenas = contrasenas;
        this.sesiones = sesiones;
        this.reloj = reloj;
    }

    public SesionEmitida cambiar(String cuentaId, String actual, String nueva) {
        CuentaSocio cuenta = cuentas.porId(cuentaId).filter(CuentaSocio::activa)
                .orElseThrow(SesionInvalidaException::new);
        if (!contrasenas.matches(actual, cuenta.getContrasenaHash())) {
            SEGURIDAD.info("Cambio de contraseña rechazado: la actual no coincide (cuenta {})", cuenta.getId());
            throw new DatosInvalidosException("actual", "Tu contraseña actual no es correcta.");
        }
        if (nueva.equals(actual)) {
            throw new DatosInvalidosException("nueva", "Elige una contraseña distinta a la actual.");
        }
        SocioResumen socio = socios.porId(cuenta.getSocioId()).orElseThrow(SesionInvalidaException::new);
        List<String> problemas = ReglasContrasena.errores(nueva, socio.nombres(), socio.apellidos(), socio.correo());
        if (!problemas.isEmpty()) {
            throw new DatosInvalidosException(Map.of("nueva", problemas));
        }
        cuenta.cambiarContrasena(contrasenas.encode(nueva), Instant.now(reloj));
        cuentas.guardar(cuenta);
        sesiones.cerrarTodas(cuenta.getId());
        SEGURIDAD.info("El socio cambió su contraseña desde el perfil (cuenta {})", cuenta.getId());
        return sesiones.abrir(cuenta);
    }
}
