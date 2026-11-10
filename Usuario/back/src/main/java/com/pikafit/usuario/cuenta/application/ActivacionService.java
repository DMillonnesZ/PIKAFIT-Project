package com.pikafit.usuario.cuenta.application;

import com.pikafit.usuario.cuenta.domain.CuentaSocio;
import com.pikafit.usuario.cuenta.domain.CuentaSocioRepository;
import com.pikafit.usuario.cuenta.domain.PropositoCodigo;
import com.pikafit.usuario.cuenta.domain.ReglasContrasena;
import com.pikafit.usuario.shared.exception.CuentaInactivaException;
import com.pikafit.usuario.shared.exception.DatosInvalidosException;
import com.pikafit.usuario.shared.security.TokenService;
import com.pikafit.usuario.socio.api.SocioConsulta;
import com.pikafit.usuario.socio.api.SocioResumen;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bson.types.ObjectId;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Activación en dos pasos, igual que el personal en el panel:
 * 1. Correo + código → autorización corta.
 * 2. Autorización + contraseña nueva + términos aceptados → cuenta ACTIVA y sesión abierta.
 */
@Service
public class ActivacionService {

    static final String PROPOSITO = "activacion";
    static final String VENCIDO = "Tu código venció. Acércate a tu sede para que te envíen uno nuevo.";

    private final CuentaSocioRepository cuentas;
    private final CuentasPorCorreo porCorreo;
    private final SocioConsulta socios;
    private final Codigos codigos;
    private final PasswordEncoder contrasenas;
    private final TokenService tokens;
    private final SesionService sesiones;
    private final PropiedadesCuenta propiedades;
    private final Clock reloj;

    ActivacionService(CuentaSocioRepository cuentas, CuentasPorCorreo porCorreo, SocioConsulta socios, Codigos codigos,
                      PasswordEncoder contrasenas, TokenService tokens, SesionService sesiones,
                      PropiedadesCuenta propiedades, Clock reloj) {
        this.cuentas = cuentas;
        this.porCorreo = porCorreo;
        this.socios = socios;
        this.codigos = codigos;
        this.contrasenas = contrasenas;
        this.tokens = tokens;
        this.sesiones = sesiones;
        this.propiedades = propiedades;
        this.reloj = reloj;
    }

    public String verificarCodigo(String correo, String codigo) {
        Instant ahora = Instant.now(reloj);
        CuentaSocio cuenta = porCorreo.buscar(correo)
                .filter(encontrada -> !encontrada.activa() && encontrada.tieneCodigo(PropositoCodigo.ACTIVACION))
                .orElseThrow(() -> new ErroresCuenta.CodigoInvalido("Revisa el código que te enviamos por correo."));
        if (!codigos.coincide(codigo, cuenta.getCodigo().getHash())) {
            cuenta.codigoEquivocado(propiedades.intentosCodigo(), ahora);
            cuentas.save(cuenta);
            if (!cuenta.tieneCodigo(PropositoCodigo.ACTIVACION)) {
                throw new ErroresCuenta.IntentosAgotados("Superaste los intentos permitidos. Acércate a tu sede "
                        + "para que te envíen un código nuevo.");
            }
            int quedan = propiedades.intentosCodigo() - cuenta.getCodigo().getIntentos();
            throw new ErroresCuenta.CodigoInvalido("El código no es correcto. Te " + (quedan == 1 ? "queda 1 intento."
                    : "quedan " + quedan + " intentos."));
        }
        if (cuenta.getCodigo().vencido(ahora)) {
            throw new ErroresCuenta.CodigoVencido(VENCIDO);
        }
        socioActivo(cuenta);
        return tokens.emitirAutorizacion(cuenta.getId().toHexString(), PROPOSITO);
    }

    public SesionEmitida activar(String autorizacion, String contrasena, boolean aceptaTerminos) {
        Instant ahora = Instant.now(reloj);
        String cuentaId = tokens.leerAutorizacion(autorizacion, PROPOSITO);
        CuentaSocio cuenta = cuentas.findById(new ObjectId(cuentaId))
                .filter(encontrada -> !encontrada.activa() && encontrada.tieneCodigo(PropositoCodigo.ACTIVACION))
                .orElseThrow(() -> new DatosInvalidosException("autorizacion",
                        "Tu cuenta ya está activada o el código cambió. Inicia sesión o vuelve a ingresar el código."));
        if (cuenta.getCodigo().vencido(ahora)) {
            throw new ErroresCuenta.CodigoVencido(VENCIDO);
        }
        SocioResumen socio = socioActivo(cuenta);
        Map<String, List<String>> errores = new LinkedHashMap<>();
        List<String> problemas = ReglasContrasena.errores(contrasena, socio.nombres(), socio.apellidos(),
                socio.correo());
        if (!problemas.isEmpty()) {
            errores.put("contrasena", problemas);
        }
        if (!aceptaTerminos) {
            errores.put("acepta_terminos", List.of("Debes aceptar los términos y condiciones para continuar."));
        }
        if (!errores.isEmpty()) {
            throw new DatosInvalidosException(errores);
        }
        cuenta.activar(contrasenas.encode(contrasena), propiedades.versionTerminos(), ahora);
        cuenta.accesoCorrecto(ahora);
        return sesiones.abrir(cuentas.save(cuenta));
    }

    private SocioResumen socioActivo(CuentaSocio cuenta) {
        SocioResumen socio = socios.porId(cuenta.getSocioId().toHexString())
                .orElseThrow(() -> new ErroresCuenta.CodigoInvalido("Revisa el código que te enviamos por correo."));
        if (!socio.activo()) {
            throw new CuentaInactivaException();
        }
        return socio;
    }
}
