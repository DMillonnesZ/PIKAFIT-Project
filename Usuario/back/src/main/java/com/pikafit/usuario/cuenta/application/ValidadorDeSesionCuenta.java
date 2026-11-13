package com.pikafit.usuario.cuenta.application;

import com.pikafit.usuario.cuenta.domain.CuentaSocio;
import com.pikafit.usuario.cuenta.domain.CuentaSocioRepository;
import com.pikafit.usuario.shared.security.ValidadorDeSesion;
import com.pikafit.usuario.socio.api.SocioConsulta;
import com.pikafit.usuario.socio.api.SocioResumen;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

/** Se consulta en cada petición: un cambio de contraseña o una desactivación en el panel rige al instante. */
@Component
class ValidadorDeSesionCuenta implements ValidadorDeSesion {

    private final CuentaSocioRepository cuentas;
    private final SocioConsulta socios;

    ValidadorDeSesionCuenta(CuentaSocioRepository cuentas, SocioConsulta socios) {
        this.cuentas = cuentas;
        this.socios = socios;
    }

    @Override
    public Validacion validar(String cuentaId, int versionSesion) {
        if (!ObjectId.isValid(cuentaId)) {
            return Validacion.de(EstadoSesion.INVALIDA);
        }
        Optional<CuentaSocio> cuenta = cuentas.findById(new ObjectId(cuentaId));
        if (cuenta.isEmpty() || !cuenta.get().activa() || cuenta.get().getVersionSesion() != versionSesion) {
            return Validacion.de(EstadoSesion.INVALIDA);
        }
        Optional<SocioResumen> socio = socios.porId(cuenta.get().getSocioId().toHexString());
        return socio.isPresent() && socio.get().activo() ? Validacion.valida(socio.get().sedeId())
                : Validacion.de(EstadoSesion.CUENTA_INACTIVA);
    }
}
