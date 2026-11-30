package com.pikafit.usuario.clinica.application.service;

import com.pikafit.usuario.clinica.api.AtencionConsulta;
import com.pikafit.usuario.clinica.application.dto.AtencionVista;
import com.pikafit.usuario.clinica.domain.model.AtencionClinica;
import com.pikafit.usuario.clinica.domain.model.Clinica;
import com.pikafit.usuario.clinica.domain.repository.AtencionRepository;
import com.pikafit.usuario.clinica.domain.repository.ClinicaRepository;
import com.pikafit.usuario.membresia.api.MembresiaActual;
import com.pikafit.usuario.membresia.api.MembresiaConsulta;
import com.pikafit.usuario.shared.exception.DatosInvalidosException;
import com.pikafit.usuario.shared.exception.NoEncontradoException;
import com.pikafit.usuario.shared.exception.OperacionNoPermitidaException;
import com.pikafit.usuario.shared.util.Identificadores;
import com.pikafit.usuario.shared.util.Tokens;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Atención del socio en una clínica afiliada:
 * 1. El socio elige la clínica y pide la atención (vale hasta el final del día; una sola pendiente a la vez).
 * 2. En la clínica, la recepción lo busca por su DNI en el panel y le muestra un QR (lo genera el panel).
 * 3. El socio escanea ese QR con la app y la atención queda registrada. Así se sabe que estuvo en el mostrador.
 * Necesita la membresía en curso, igual que las demás funciones del socio.
 */
@Service
public class AtencionService implements AtencionConsulta {

    private static final String QR_NO_VALIDO = "Este QR no es el de tu atención o ya venció. Pide en recepción que "
            + "generen uno nuevo.";

    private final AtencionRepository atenciones;
    private final ClinicaRepository clinicas;
    private final MembresiaConsulta membresias;
    private final Clock reloj;

    AtencionService(AtencionRepository atenciones, ClinicaRepository clinicas, MembresiaConsulta membresias,
                    Clock reloj) {
        this.atenciones = atenciones;
        this.clinicas = clinicas;
        this.membresias = membresias;
        this.reloj = reloj;
    }

    public AtencionVista solicitar(String socioId, String identificadorClinica) {
        Clinica clinica = Identificadores.extraerCodigo(identificadorClinica)
                .flatMap(clinicas::disponiblePorCodigo)
                .orElseThrow(() -> new NoEncontradoException(ClinicaService.CLINICA_NO_DISPONIBLE));
        Optional<MembresiaActual> membresia = membresias.actual(socioId);
        if (membresia.isEmpty() || !membresia.get().estado().habilitada()) {
            throw new OperacionNoPermitidaException(membresia.map(MembresiaActual::mensaje)
                    .filter(mensaje -> mensaje != null && !mensaje.isBlank())
                    .orElse("Necesitas una membresía vigente para pedir tu atención. Acércate a tu sede."));
        }
        Instant ahora = Instant.now(reloj);
        Instant finDelDia = LocalDate.now(reloj).plusDays(1).atStartOfDay(reloj.getZone()).toInstant();
        AtencionClinica atencion = AtencionClinica.nueva(Identificadores.nuevoCodigo(), socioId, clinica.getId(),
                ahora, finDelDia);
        atenciones.reemplazarPendiente(atencion);
        return vista(atencion, clinica);
    }

    /** La pendiente de hoy, si tiene una. */
    public Optional<AtencionVista> actual(String socioId) {
        Instant ahora = Instant.now(reloj);
        return atenciones.pendiente(socioId, ahora).map(atencion -> vista(atencion, clinicaDe(atencion)));
    }

    public void cancelar(String socioId) {
        atenciones.borrarPendiente(socioId);
    }

    /** El socio escanea el QR que le muestra la recepción. */
    public AtencionVista escanear(String socioId, String texto) {
        String qr = texto == null ? "" : texto.strip();
        if (!qr.startsWith(AtencionClinica.PREFIJO_QR) || qr.length() <= AtencionClinica.PREFIJO_QR.length()) {
            throw new DatosInvalidosException("qr", "Este QR no es de una clínica de PikaFit.");
        }
        Instant ahora = Instant.now(reloj);
        AtencionClinica atencion = atenciones.pendiente(socioId, ahora)
                .orElseThrow(() -> new OperacionNoPermitidaException(
                        "No tienes una atención pendiente. Elige la clínica y pide tu atención primero."));
        String hash = Tokens.sha256(qr.substring(AtencionClinica.PREFIJO_QR.length()));
        if (!atencion.aceptaQr(hash, ahora)) {
            throw new DatosInvalidosException("qr", QR_NO_VALIDO);
        }
        atencion.atender(ahora);
        if (!atenciones.marcarAtendida(atencion)) {
            throw new DatosInvalidosException("qr", QR_NO_VALIDO);
        }
        return vista(atencion, clinicaDe(atencion));
    }

    @Override
    public Optional<Instant> ultimaAtendida(String socioId) {
        return atenciones.ultimaAtendida(socioId);
    }

    private Clinica clinicaDe(AtencionClinica atencion) {
        return clinicas.porId(atencion.getClinicaId()).orElse(null);
    }

    private static AtencionVista vista(AtencionClinica atencion, Clinica clinica) {
        String nombre = clinica == null ? "Clínica" : clinica.getNombre();
        String identificador = clinica == null ? null : Identificadores.armar(clinica.getCodigo(), clinica.getNombre());
        String mensaje = atencion.getEstado() == AtencionClinica.Estado.ATENDIDA
                ? "Atención registrada en " + nombre + ". Cuando tengas tus resultados, súbelos en PikaFit."
                : "Acércate hoy a la recepción de " + nombre + " con tu DNI y escanea el QR que te muestren.";
        return new AtencionVista(atencion.getCodigo(), identificador, nombre,
                atencion.getEstado().name().toLowerCase(java.util.Locale.ROOT), atencion.getCreadaEn(),
                atencion.getVenceEn(), atencion.getAtendidaEn(), mensaje);
    }
}
