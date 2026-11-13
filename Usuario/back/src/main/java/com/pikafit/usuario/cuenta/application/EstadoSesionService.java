package com.pikafit.usuario.cuenta.application;

import com.pikafit.usuario.cuenta.domain.CuentaSocio;
import com.pikafit.usuario.cuenta.domain.CuentaSocioRepository;
import com.pikafit.usuario.resultado.api.ResultadosConsulta;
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
 * pendiente, en este orden: aceptar una nueva versión de los términos y subir resultados médicos vigentes.
 */
@Service
public class EstadoSesionService {

    public static final String TERMINOS = "terminos";
    public static final String RESULTADOS = "resultados";

    private final CuentaSocioRepository cuentas;
    private final SocioConsulta socios;
    private final ResultadosConsulta resultados;
    private final PropiedadesCuenta propiedades;
    private final Clock reloj;

    EstadoSesionService(CuentaSocioRepository cuentas, SocioConsulta socios, ResultadosConsulta resultados,
                        PropiedadesCuenta propiedades, Clock reloj) {
        this.cuentas = cuentas;
        this.socios = socios;
        this.resultados = resultados;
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
        if (!resultados.estado(socio.id()).vigente()) {
            pendientes.add(RESULTADOS);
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
