package com.pikafit.usuario.clinica.domain.repository;

import com.pikafit.usuario.clinica.domain.model.AtencionClinica;
import java.time.Instant;
import java.util.Optional;

/** Puerto: las solicitudes de atención del socio en las clínicas. */
public interface AtencionRepository {

    /** La pendiente del socio que aún no vence (hay una como máximo). */
    Optional<AtencionClinica> pendiente(String socioId, Instant ahora);

    /** Guarda la solicitud nueva y borra la pendiente anterior del socio, si había: solo vale una. */
    void reemplazarPendiente(AtencionClinica atencion);

    void borrarPendiente(String socioId);

    /** Marca como atendida (solo si sigue pendiente); false si otro escaneo la atendió antes. */
    boolean marcarAtendida(AtencionClinica atencion);

    Optional<Instant> ultimaAtendida(String socioId);
}
