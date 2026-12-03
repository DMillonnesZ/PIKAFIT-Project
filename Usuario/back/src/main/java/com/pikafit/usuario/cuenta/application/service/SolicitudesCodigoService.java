package com.pikafit.usuario.cuenta.application.service;

import com.pikafit.usuario.correo.api.CorreoCodigo;
import com.pikafit.usuario.correo.api.EnvioCorreo;
import com.pikafit.usuario.cuenta.application.config.PropiedadesCuenta;
import com.pikafit.usuario.cuenta.domain.model.CuentaSocio;
import com.pikafit.usuario.cuenta.domain.model.PropositoCodigo;
import com.pikafit.usuario.cuenta.domain.model.SolicitudCodigo;
import com.pikafit.usuario.cuenta.domain.repository.CuentaSocioRepository;
import com.pikafit.usuario.cuenta.domain.repository.SolicitudCodigoRepository;
import com.pikafit.usuario.socio.api.SocioConsulta;
import com.pikafit.usuario.socio.api.SocioResumen;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Atiende las solicitudes de código que deja el panel (al registrar un socio, con "Reenviar código", al reactivarlo y
 * al cambiarle el correo): crea la cuenta si no existe, genera el código de activación y envía el correo. Si la cuenta
 * ya estaba activa con otro correo, vuelve a quedar pendiente para que la active con el correo nuevo.
 *
 * Cada solicitud se toma de forma atómica (findAndModify), así dos instancias del back nunca envían el mismo
 * correo. Si el envío falla, la solicitud vuelve a intentarse pasado un rato.
 */
@Service
public class SolicitudesCodigoService {

    private static final Logger REGISTRO = LoggerFactory.getLogger(SolicitudesCodigoService.class);

    private final SolicitudCodigoRepository solicitudes;
    private final CuentaSocioRepository cuentas;
    private final SocioConsulta socios;
    private final Codigos codigos;
    private final EnvioCorreo correos;
    private final PropiedadesCuenta propiedades;
    private final Clock reloj;

    SolicitudesCodigoService(SolicitudCodigoRepository solicitudes, CuentaSocioRepository cuentas, SocioConsulta socios,
                             Codigos codigos, EnvioCorreo correos, PropiedadesCuenta propiedades, Clock reloj) {
        this.solicitudes = solicitudes;
        this.cuentas = cuentas;
        this.socios = socios;
        this.codigos = codigos;
        this.correos = correos;
        this.propiedades = propiedades;
        this.reloj = reloj;
    }

    @Scheduled(fixedDelayString = "${app.cuenta.revisar-solicitudes:PT10S}")
    void revisar() {
        if (propiedades.atenderSolicitudes()) {
            atenderPendientes();
        }
    }

    /** Atiende todas las solicitudes pendientes; devuelve cuántas atendió. */
    public int atenderPendientes() {
        int atendidas = 0;
        Optional<SolicitudCodigo> solicitud;
        while ((solicitud = tomarSiguiente()).isPresent()) {
            atender(solicitud.get());
            atendidas++;
        }
        return atendidas;
    }

    private Optional<SolicitudCodigo> tomarSiguiente() {
        return solicitudes.tomarSiguiente(Instant.now(reloj), propiedades.reintentoSolicitud());
    }

    private void atender(SolicitudCodigo solicitud) {
        Instant ahora = Instant.now(reloj);
        Optional<SocioResumen> socio = socios.porId(solicitud.socioId()).filter(SocioResumen::activo);
        if (socio.isEmpty()) {
            terminar(solicitud, SolicitudCodigo.SOCIO_NO_DISPONIBLE);
            return;
        }
        CuentaSocio cuenta = cuentas.porSocio(solicitud.socioId())
                .orElseGet(() -> CuentaSocio.nueva(solicitud.socioId(), socio.get().correo(), ahora));
        if (cuenta.activa()) {
            if (cuenta.correoVigente(socio.get().correo())) {
                terminar(solicitud, SolicitudCodigo.YA_ACTIVA);
                return;
            }
            // El panel le cambió el correo: activa su cuenta de nuevo con el código que le llega al correo nuevo
            cuenta.reiniciarPorCambioDeCorreo(socio.get().correo(), ahora);
            REGISTRO.info("Cambio de correo del socio {}: su cuenta vuelve a quedar pendiente de activar",
                    solicitud.socioId());
        }
        String codigo = codigos.generar();
        cuenta.actualizarCorreo(socio.get().correo(), ahora);
        cuenta.nuevoCodigo(PropositoCodigo.ACTIVACION, codigos.hash(codigo), ahora, propiedades.vigenciaActivacion());
        cuenta = cuentas.guardar(cuenta);
        try {
            correos.enviarCodigo(new CorreoCodigo(socio.get().correo(), socio.get().nombres(), codigo,
                    CorreoCodigo.Tipo.ACTIVACION, cuenta.getCodigo().getVenceEn()));
        } catch (RuntimeException error) {
            // Queda sin atender: se vuelve a intentar pasado el tiempo de reintento
            REGISTRO.warn("No se pudo enviar el código de activación del socio {}: se reintentará",
                    solicitud.socioId());
            return;
        }
        terminar(solicitud, SolicitudCodigo.ENVIADO);
    }

    private void terminar(SolicitudCodigo solicitud, String resultado) {
        solicitudes.terminar(solicitud.id(), resultado, Instant.now(reloj));
    }
}
