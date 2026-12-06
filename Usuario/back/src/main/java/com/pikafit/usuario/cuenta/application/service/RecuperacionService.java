package com.pikafit.usuario.cuenta.application.service;

import com.pikafit.usuario.correo.api.CorreoCodigo;
import com.pikafit.usuario.correo.api.EnvioCorreo;
import com.pikafit.usuario.cuenta.application.config.PropiedadesCuenta;
import com.pikafit.usuario.cuenta.application.exception.ErroresCuenta;
import com.pikafit.usuario.cuenta.domain.model.CuentaSocio;
import com.pikafit.usuario.cuenta.domain.model.PropositoCodigo;
import com.pikafit.usuario.cuenta.domain.repository.CuentaSocioRepository;
import com.pikafit.usuario.cuenta.domain.service.ReglasContrasena;
import com.pikafit.usuario.shared.exception.DatosInvalidosException;
import com.pikafit.usuario.shared.security.TokenService;
import com.pikafit.usuario.socio.api.SocioConsulta;
import com.pikafit.usuario.socio.api.SocioResumen;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * "¿Olvidaste tu contraseña?": código por correo (10 minutos), luego contraseña nueva. Al pedir el código la
 * respuesta es siempre la misma, exista o no la cuenta. Cambiar la contraseña cierra todas las sesiones.
 */
@Service
public class RecuperacionService {

    static final String PROPOSITO = "recuperacion";

    private final CuentaSocioRepository cuentas;
    private final CuentasPorCorreo porCorreo;
    private final SocioConsulta socios;
    private final Codigos codigos;
    private final PasswordEncoder contrasenas;
    private final TokenService tokens;
    private final SesionService sesiones;
    private final EnvioCorreo correos;
    private final PropiedadesCuenta propiedades;
    private final BloqueoAcceso bloqueo;
    private final Clock reloj;

    RecuperacionService(CuentaSocioRepository cuentas, CuentasPorCorreo porCorreo, SocioConsulta socios, Codigos codigos,
                        PasswordEncoder contrasenas, TokenService tokens, SesionService sesiones, EnvioCorreo correos,
                        PropiedadesCuenta propiedades, BloqueoAcceso bloqueo, Clock reloj) {
        this.cuentas = cuentas;
        this.porCorreo = porCorreo;
        this.socios = socios;
        this.codigos = codigos;
        this.contrasenas = contrasenas;
        this.tokens = tokens;
        this.sesiones = sesiones;
        this.correos = correos;
        this.propiedades = propiedades;
        this.bloqueo = bloqueo;
        this.reloj = reloj;
    }

    public void solicitar(String correo) {
        Instant ahora = Instant.now(reloj);
        Optional<CuentaSocio> encontrada = porCorreo.buscar(correo)
                .filter(CuentaSocio::activa);
        if (encontrada.isEmpty()) {
            return;
        }
        CuentaSocio cuenta = encontrada.get();
        Optional<SocioResumen> socio = socios.porId(cuenta.getSocioId()).filter(SocioResumen::activo);
        boolean reciente = cuenta.tieneCodigo(PropositoCodigo.RECUPERACION)
                && cuenta.getCodigo().getEnviadoEn().plus(propiedades.esperaReenvio()).isAfter(ahora);
        if (socio.isEmpty() || reciente) {
            return;
        }
        String codigo = codigos.generar();
        cuenta.nuevoCodigo(PropositoCodigo.RECUPERACION, codigos.hash(codigo), ahora,
                propiedades.vigenciaRecuperacion());
        cuentas.guardar(cuenta);
        correos.enviarCodigo(new CorreoCodigo(cuenta.getCorreo(), socio.get().nombres(), codigo,
                CorreoCodigo.Tipo.RECUPERACION, cuenta.getCodigo().getVenceEn()));
    }

    public String verificarCodigo(String correo, String codigo) {
        Instant ahora = Instant.now(reloj);
        CuentaSocio cuenta = porCorreo.buscar(correo)
                .filter(encontrada -> encontrada.activa() && encontrada.tieneCodigo(PropositoCodigo.RECUPERACION))
                .orElseThrow(() -> new ErroresCuenta.CodigoInvalido("Revisa el código o solicita uno nuevo."));
        if (!codigos.coincide(codigo, cuenta.getCodigo().getHash())) {
            cuenta.codigoEquivocado(propiedades.intentosCodigo(), ahora);
            cuentas.guardar(cuenta);
            if (!cuenta.tieneCodigo(PropositoCodigo.RECUPERACION)) {
                throw new ErroresCuenta.IntentosAgotados("Superaste los intentos permitidos. Solicita un código nuevo.");
            }
            throw new ErroresCuenta.CodigoInvalido("El código no es correcto.");
        }
        if (cuenta.getCodigo().vencido(ahora)) {
            throw new ErroresCuenta.CodigoVencido("El código venció. Solicita uno nuevo.");
        }
        return tokens.emitirAutorizacion(cuenta.getId(), PROPOSITO);
    }

    public void cambiarContrasena(String autorizacion, String contrasena) {
        Instant ahora = Instant.now(reloj);
        String cuentaId = tokens.leerAutorizacion(autorizacion, PROPOSITO);
        CuentaSocio cuenta = cuentas.porId(cuentaId)
                .filter(encontrada -> encontrada.activa() && encontrada.tieneCodigo(PropositoCodigo.RECUPERACION)
                        && !encontrada.getCodigo().vencido(ahora))
                .orElseThrow(() -> new DatosInvalidosException("autorizacion",
                        "La autorización ya se usó o venció. Solicita un código nuevo."));
        SocioResumen socio = socios.porId(cuenta.getSocioId())
                .orElseThrow(() -> new DatosInvalidosException("autorizacion", "Solicita un código nuevo."));
        List<String> problemas = ReglasContrasena.errores(contrasena, socio.nombres(), socio.apellidos(),
                socio.correo());
        if (!problemas.isEmpty()) {
            throw new DatosInvalidosException(Map.of("contrasena", problemas));
        }
        cuenta.cambiarContrasena(contrasenas.encode(contrasena), ahora);
        bloqueo.levantar(socio.correo());  // con la contraseña nueva se levanta cualquier bloqueo
        cuentas.guardar(cuenta);
        sesiones.cerrarTodas(cuenta.getId());
    }
}
