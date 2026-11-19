package com.pikafit.usuario.cuenta.domain.repository;

import com.pikafit.usuario.cuenta.domain.model.SolicitudCodigo;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Puerto: la cola de solicitudes de código que deja el panel. Contrato con el panel: el panel crea la solicitud y
 * aquí solo se marca que se está procesando y cómo terminó.
 */
public interface SolicitudCodigoRepository {

    /**
     * Toma la siguiente pendiente (la más antigua) y la marca como "en proceso" en un solo paso, para que dos
     * instancias del back nunca atiendan la misma. Una que quedó en proceso más de "reintento" se vuelve a tomar.
     */
    Optional<SolicitudCodigo> tomarSiguiente(Instant ahora, Duration reintento);

    void terminar(String id, String resultado, Instant ahora);
}
