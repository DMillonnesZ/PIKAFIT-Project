package com.pikafit.usuario.socio.domain.repository;

import com.pikafit.usuario.socio.domain.model.Ficha;
import java.time.Instant;
import java.util.Optional;

/** Contrato de persistencia de la ficha del socio (lo que completa en su perfil, con su foto). */
public interface FichaRepository {

    Optional<Ficha> delSocio(String socioId);

    void guardar(String socioId, Ficha ficha, Instant ahora);
}
