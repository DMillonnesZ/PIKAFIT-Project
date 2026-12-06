package com.pikafit.usuario.cuenta.application.service;

import com.pikafit.usuario.cuenta.domain.model.CuentaSocio;
import com.pikafit.usuario.cuenta.domain.repository.CuentaSocioRepository;
import com.pikafit.usuario.shared.security.ValidadorDeSesion;
import com.pikafit.usuario.socio.api.SocioConsulta;
import com.pikafit.usuario.socio.api.SocioResumen;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Se consulta en cada petición: un cambio de contraseña, una desactivación o un cambio de correo en el panel rige al
 * instante.
 */
@Component
public class ValidadorDeSesionCuenta implements ValidadorDeSesion {

    private final CuentaSocioRepository cuentas;
    private final SocioConsulta socios;

    ValidadorDeSesionCuenta(CuentaSocioRepository cuentas, SocioConsulta socios) {
        this.cuentas = cuentas;
        this.socios = socios;
    }

    @Override
    public Validacion validar(String cuentaId, int versionSesion) {
        Optional<CuentaSocio> cuenta = cuentas.porId(cuentaId);
        if (cuenta.isEmpty() || !cuenta.get().activa() || cuenta.get().getVersionSesion() != versionSesion) {
            return Validacion.de(EstadoSesion.INVALIDA);
        }
        Optional<SocioResumen> socio = socios.porId(cuenta.get().getSocioId());
        if (socio.isPresent() && !cuenta.get().correoVigente(socio.get().correo())) {
            return Validacion.de(EstadoSesion.INVALIDA);  // el panel le cambió el correo: debe activar su cuenta de nuevo
        }
        return socio.isPresent() && socio.get().activo() ? Validacion.valida(socio.get().sedeId())
                : Validacion.de(EstadoSesion.CUENTA_INACTIVA);
    }
}
