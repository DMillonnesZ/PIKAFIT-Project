package com.pikafit.usuario.cuenta.domain.repository;

import com.pikafit.usuario.cuenta.domain.model.CuentaSocio;
import java.util.Optional;

/** Puerto: guardar y buscar cuentas de socio, sin saber dónde están guardadas. */
public interface CuentaSocioRepository {

    /** Un id mal formado se trata como inexistente. */
    Optional<CuentaSocio> porId(String id);

    Optional<CuentaSocio> porSocio(String socioId);

    Optional<CuentaSocio> porGoogle(String googleSub);

    /** Devuelve la cuenta guardada (con su id y su nueva versión). Falla si otra petición la cambió antes. */
    CuentaSocio guardar(CuentaSocio cuenta);
}
