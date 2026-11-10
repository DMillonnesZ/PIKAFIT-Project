package com.pikafit.usuario.cuenta.application;

import com.pikafit.usuario.correo.api.CorreoCodigo;
import com.pikafit.usuario.correo.api.EnvioCorreo;
import com.pikafit.usuario.cuenta.domain.CuentaSocio;
import com.pikafit.usuario.cuenta.domain.CuentaSocioRepository;
import com.pikafit.usuario.cuenta.domain.PropositoCodigo;
import com.pikafit.usuario.cuenta.domain.SolicitudCodigo;
import com.pikafit.usuario.socio.api.SocioConsulta;
import com.pikafit.usuario.socio.api.SocioResumen;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Atiende las solicitudes de código que deja el panel (al registrar un socio y con "Reenviar código"): crea la
 * cuenta si no existe, genera el código de activación y envía el correo.
 *
 * Cada solicitud se toma de forma atómica (findAndModify), así dos instancias del back nunca envían el mismo
 * correo. Si el envío falla, la solicitud vuelve a intentarse pasado un rato.
 */
@Service
public class SolicitudesCodigoService {

    static final String ENVIADO = "enviado";
    static final String YA_ACTIVA = "ya_activa";
    static final String SOCIO_NO_DISPONIBLE = "socio_no_disponible";

    private static final Logger REGISTRO = LoggerFactory.getLogger(SolicitudesCodigoService.class);

    private final MongoTemplate mongo;
    private final CuentaSocioRepository cuentas;
    private final SocioConsulta socios;
    private final Codigos codigos;
    private final EnvioCorreo correos;
    private final PropiedadesCuenta propiedades;
    private final Clock reloj;

    SolicitudesCodigoService(MongoTemplate mongo, CuentaSocioRepository cuentas, SocioConsulta socios,
                             Codigos codigos, EnvioCorreo correos, PropiedadesCuenta propiedades, Clock reloj) {
        this.mongo = mongo;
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
        Instant ahora = Instant.now(reloj);
        Query pendiente = Query.query(Criteria.where("atendida_en").isNull().orOperator(
                        Criteria.where("procesando_desde").isNull(),
                        Criteria.where("procesando_desde").lt(ahora.minus(propiedades.reintentoSolicitud()))))
                .with(Sort.by("fecha_solicitud"));
        return Optional.ofNullable(mongo.findAndModify(pendiente, Update.update("procesando_desde", ahora),
                FindAndModifyOptions.options().returnNew(true), SolicitudCodigo.class));
    }

    private void atender(SolicitudCodigo solicitud) {
        Instant ahora = Instant.now(reloj);
        Optional<SocioResumen> socio = socios.porId(solicitud.getSocioId().toHexString()).filter(SocioResumen::activo);
        if (socio.isEmpty()) {
            terminar(solicitud, SOCIO_NO_DISPONIBLE);
            return;
        }
        CuentaSocio cuenta = cuentas.findBySocioId(solicitud.getSocioId())
                .orElseGet(() -> CuentaSocio.nueva(solicitud.getSocioId(), socio.get().correo(), ahora));
        if (cuenta.activa()) {
            terminar(solicitud, YA_ACTIVA);
            return;
        }
        String codigo = codigos.generar();
        cuenta.actualizarCorreo(socio.get().correo(), ahora);
        cuenta.nuevoCodigo(PropositoCodigo.ACTIVACION, codigos.hash(codigo), ahora, propiedades.vigenciaActivacion());
        cuenta = cuentas.save(cuenta);
        try {
            correos.enviarCodigo(new CorreoCodigo(socio.get().correo(), socio.get().nombres(), codigo,
                    CorreoCodigo.Tipo.ACTIVACION, cuenta.getCodigo().getVenceEn()));
        } catch (RuntimeException error) {
            // Queda sin atender: se vuelve a intentar pasado el tiempo de reintento
            REGISTRO.warn("No se pudo enviar el código de activación del socio {}: se reintentará",
                    solicitud.getSocioId());
            return;
        }
        terminar(solicitud, ENVIADO);
    }

    private void terminar(SolicitudCodigo solicitud, String resultado) {
        mongo.updateFirst(Query.query(Criteria.where("_id").is(solicitud.getId())),
                Update.update("atendida_en", Instant.now(reloj)).set("resultado", resultado), SolicitudCodigo.class);
    }
}
