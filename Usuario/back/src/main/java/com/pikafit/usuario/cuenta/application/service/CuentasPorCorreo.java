package com.pikafit.usuario.cuenta.application.service;

import com.pikafit.usuario.cuenta.domain.model.CuentaSocio;
import com.pikafit.usuario.cuenta.domain.repository.CuentaSocioRepository;
import com.pikafit.usuario.socio.api.SocioConsulta;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Busca la cuenta por el correo del socio. El correo se toma siempre de "socios" (lo administra el panel). Si el
 * panel lo cambió y la cuenta ya estaba activa con el anterior, no se encuentra: el socio debe activarla de nuevo con
 * el código que le llega al correo nuevo.
 */
@Component
public class CuentasPorCorreo {

    private final SocioConsulta socios;
    private final CuentaSocioRepository cuentas;

    CuentasPorCorreo(SocioConsulta socios, CuentaSocioRepository cuentas) {
        this.socios = socios;
        this.cuentas = cuentas;
    }

    Optional<CuentaSocio> buscar(String correo) {
        return socios.porCorreo(normalizar(correo))
                .flatMap(socio -> cuentas.porSocio(socio.id())
                        .filter(cuenta -> !cuenta.activa() || cuenta.correoVigente(socio.correo())));
    }

    static String normalizar(String correo) {
        return correo == null ? "" : correo.strip().toLowerCase(Locale.ROOT);
    }
}
