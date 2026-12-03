package com.pikafit.usuario.cuenta.application.service;

import com.pikafit.usuario.clinica.api.AtencionConsulta;
import com.pikafit.usuario.cuenta.application.config.PropiedadesCuenta;
import com.pikafit.usuario.cuenta.application.dto.SesionEmitida;
import com.pikafit.usuario.cuenta.domain.model.CuentaSocio;
import com.pikafit.usuario.cuenta.domain.repository.CuentaSocioRepository;
import com.pikafit.usuario.resultado.api.EstadoResultados;
import com.pikafit.usuario.resultado.api.ResultadosConsulta;
import com.pikafit.usuario.shared.exception.DatosInvalidosException;
import com.pikafit.usuario.shared.exception.SesionInvalidaException;
import com.pikafit.usuario.shared.security.ChequeoDelSocio;
import com.pikafit.usuario.socio.api.SocioConsulta;
import com.pikafit.usuario.socio.api.SocioResumen;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Quién es y qué le falta hacer antes de entrar al inicio. La app no decide: muestra la pantalla del primer
 * pendiente, en este orden: aceptar una nueva versión de los términos, atenderse en una clínica afiliada (si sus
 * resultados no están vigentes y no se atendió desde que vencieron) y subir resultados médicos vigentes.
 * Sin pendientes, el chequeo está completo y se abre el espacio del socio (la seguridad lo consulta en esas rutas).
 */
@Service
public class EstadoSesionService implements ChequeoDelSocio {

    public static final String TERMINOS = "terminos";
    public static final String ATENCION = "atencion";
    public static final String RESULTADOS = "resultados";

    private final CuentaSocioRepository cuentas;
    private final SocioConsulta socios;
    private final ResultadosConsulta resultados;
    private final AtencionConsulta atenciones;
    private final PropiedadesCuenta propiedades;
    private final Clock reloj;

    EstadoSesionService(CuentaSocioRepository cuentas, SocioConsulta socios, ResultadosConsulta resultados,
                        AtencionConsulta atenciones, PropiedadesCuenta propiedades, Clock reloj) {
        this.cuentas = cuentas;
        this.socios = socios;
        this.resultados = resultados;
        this.atenciones = atenciones;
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
        return estado(cuentas.guardar(cuenta));
    }

    @Override
    public boolean completo(String cuentaId) {
        return cuentas.porId(cuentaId).map(cuenta -> estado(cuenta).pendientes().isEmpty()).orElse(false);
    }

    SesionEmitida.EstadoSesion estado(CuentaSocio cuenta) {
        SocioResumen socio = socios.porId(cuenta.getSocioId()).orElseThrow(SesionInvalidaException::new);
        List<String> pendientes = new ArrayList<>();
        if (cuenta.debeAceptarTerminos(propiedades.versionTerminos())) {
            pendientes.add(TERMINOS);
        }
        EstadoResultados salud = resultados.estado(socio.id());
        if (!salud.vigente()) {
            if (!atendidoDesde(socio.id(), salud.vigenteHasta())) {
                pendientes.add(ATENCION);
            }
            pendientes.add(RESULTADOS);
        }
        return new SesionEmitida.EstadoSesion(socio.identificador(), socio.nombres(), socio.apellidos(),
                socio.correo(), List.copyOf(pendientes));
    }

    /** Se atendió en una clínica después de que vencieron sus últimos resultados (o alguna vez, si nunca subió). */
    private boolean atendidoDesde(String socioId, LocalDate vencieron) {
        return atenciones.ultimaAtendida(socioId)
                .map(atendida -> vencieron == null || !atendida.atZone(reloj.getZone()).toLocalDate().isBefore(vencieron))
                .orElse(false);
    }

    private CuentaSocio buscar(String cuentaId) {
        return cuentas.porId(cuentaId).orElseThrow(SesionInvalidaException::new);
    }
}
