package com.pikafit.usuario.cuenta.domain.repository;

import com.pikafit.usuario.cuenta.domain.model.SesionSocio;
import java.time.Instant;
import java.util.Optional;

/** Puerto: las sesiones abiertas de las cuentas, sin saber dónde están guardadas. */
public interface SesionSocioRepository {

    SesionSocio guardar(SesionSocio sesion);

    Optional<SesionSocio> porTokenHash(String tokenHash);

    /** Revoca todas las sesiones aún abiertas de la cuenta (cambio de contraseña o token robado). */
    void revocarTodas(String cuentaId, Instant ahora);
}
