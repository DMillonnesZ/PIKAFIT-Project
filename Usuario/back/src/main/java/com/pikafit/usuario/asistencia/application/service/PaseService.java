package com.pikafit.usuario.asistencia.application.service;

import com.pikafit.usuario.asistencia.application.dto.PaseGenerado;
import com.pikafit.usuario.asistencia.domain.model.PaseSocio;
import com.pikafit.usuario.asistencia.domain.repository.PaseRepository;
import com.pikafit.usuario.shared.util.Tokens;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;

/**
 * Genera el pase del socio. La app pide uno nuevo cuando vence (cada 60 segundos) mientras la pantalla "Mi pase"
 * está abierta. Si el socio está desactivado en el panel, la seguridad ya rechazó la petición antes de llegar aquí;
 * si su plan venció, el panel lo avisa al leer el pase.
 */
@Service
public class PaseService {

    private final PaseRepository pases;
    private final Clock reloj;

    PaseService(PaseRepository pases, Clock reloj) {
        this.pases = pases;
        this.reloj = reloj;
    }

    public PaseGenerado generar(String socioId) {
        Instant ahora = Instant.now(reloj);
        String token = Tokens.nuevo();
        PaseSocio pase = PaseSocio.nuevo(socioId, Tokens.sha256(token), ahora);
        pases.reemplazar(pase);
        return new PaseGenerado(PaseSocio.PREFIJO_QR + token, pase.expira(), PaseSocio.VIGENCIA.toSeconds());
    }
}
