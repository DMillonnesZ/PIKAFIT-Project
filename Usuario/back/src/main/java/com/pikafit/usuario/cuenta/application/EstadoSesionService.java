package com.pikafit.usuario.cuenta.application;

import com.pikafit.usuario.cuenta.domain.CuentaSocio;
import com.pikafit.usuario.cuenta.domain.CuentaSocioRepository;
import com.pikafit.usuario.shared.exception.DatosInvalidosException;
import com.pikafit.usuario.shared.exception.SesionInvalidaException;
import com.pikafit.usuario.socio.api.SocioConsulta;
import com.pikafit.usuario.socio.api.SocioResumen;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;

/**
 * Quién es y qué le falta hacer antes de entrar al inicio. La app no decide: muestra la pantalla del primer
 * pendiente. Hoy: aceptar una nueva versión de los términos; en la fase de resultados se suma "analisis".
 */
@Service
public class EstadoSesionService {

    public static final String TERMINOS = "terminos";

    private final CuentaSocioRepository cuentas;
    private final SocioConsulta socios;
    private final PropiedadesCuenta propiedades;
    private final Clock reloj;

    EstadoSesionService(CuentaSocioRepository cuentas, SocioConsulta socios, PropiedadesCuenta propiedades,
                        Clock reloj) {
        this.cuentas = cuentas;
        this.socios = socios;
        this.propiedades = propiedades;
        this.reloj = reloj;
    }

    public SesionEmitida.EstadoSesion estado(String cuentaId) {
        return estado(buscar(cuentaId));
    }

    public SesionEmitida.EstadoSesion aceptarTerminos(String cuentaId, int version) {
        CuentaSocio cuenta = buscar(cuentaId);
        if (version != propiedades.versionTerminos()) {
            throw new DatosInvalidosException("version",
                    "Los términos cambiaron. Vuelve a leerlos antes de aceptar.");
        }
        cuenta.aceptarTerminos(version, Instant.now(reloj));
        return estado(cuentas.save(cuenta));
    }

    SesionEmitida.EstadoSesion estado(CuentaSocio cuenta) {
        SocioResumen socio = socios.porId(cuenta.getSocioId().toHexString()).orElseThrow(SesionInvalidaException::new);
        List<String> pendientes = new ArrayList<>();
        if (cuenta.debeAceptarTerminos(propiedades.versionTerminos())) {
            pendientes.add(TERMINOS);
        }
        return new SesionEmitida.EstadoSesion(socio.identificador(), socio.nombres(), socio.apellidos(),
                socio.correo(), List.copyOf(pendientes));
    }

    private CuentaSocio buscar(String cuentaId) {
        if (!ObjectId.isValid(cuentaId)) {
            throw new SesionInvalidaException();
        }
        return cuentas.findById(new ObjectId(cuentaId)).orElseThrow(SesionInvalidaException::new);
    }
}
