package com.pikafit.usuario.cuenta.application;

import com.pikafit.usuario.cuenta.domain.CuentaSocio;
import com.pikafit.usuario.cuenta.domain.CuentaSocioRepository;
import com.pikafit.usuario.socio.api.SocioConsulta;
import java.util.Locale;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

/**
 * Busca la cuenta por el correo del socio. El correo se toma siempre de "socios" (lo administra el panel): si el
 * panel lo corrige, el socio entra con el correo nuevo sin tocar su cuenta.
 */
@Component
class CuentasPorCorreo {

    private final SocioConsulta socios;
    private final CuentaSocioRepository cuentas;

    CuentasPorCorreo(SocioConsulta socios, CuentaSocioRepository cuentas) {
        this.socios = socios;
        this.cuentas = cuentas;
    }

    Optional<CuentaSocio> buscar(String correo) {
        return socios.porCorreo(normalizar(correo))
                .flatMap(socio -> cuentas.findBySocioId(new ObjectId(socio.id())));
    }

    static String normalizar(String correo) {
        return correo == null ? "" : correo.strip().toLowerCase(Locale.ROOT);
    }
}
