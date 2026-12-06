package com.pikafit.usuario.socio.application.service;

import com.pikafit.usuario.shared.util.Identificadores;
import com.pikafit.usuario.socio.api.FichaSocio;
import com.pikafit.usuario.socio.api.PlanDelSocio;
import com.pikafit.usuario.socio.api.SocioConsulta;
import com.pikafit.usuario.socio.api.SocioResumen;
import com.pikafit.usuario.socio.domain.model.Socio;
import com.pikafit.usuario.socio.domain.repository.FichaRepository;
import com.pikafit.usuario.socio.domain.repository.SocioRepository;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Implementa el contrato público del Socio para los demás módulos. */
@Service
class SocioConsultaService implements SocioConsulta {

    private final SocioRepository socios;
    private final FichaRepository fichas;

    SocioConsultaService(SocioRepository socios, FichaRepository fichas) {
        this.socios = socios;
        this.fichas = fichas;
    }

    @Override
    public Optional<SocioResumen> porId(String id) {
        return socios.porId(id).map(SocioConsultaService::resumen);
    }

    @Override
    public Optional<SocioResumen> porCorreo(String correo) {
        if (correo == null || correo.isBlank()) {
            return Optional.empty();
        }
        return socios.porCorreo(correo.strip().toLowerCase(Locale.ROOT)).map(SocioConsultaService::resumen);
    }

    @Override
    public Optional<PlanDelSocio> plan(String id) {
        return socios.porId(id).map(socio -> new PlanDelSocio(socio.getPlanId(), socio.getPlanNombre(),
                socio.getFechaInicio(), socio.getFechaFin()));
    }

    @Override
    public Optional<FichaSocio> ficha(String id) {
        return fichas.delSocio(id).map(ficha -> new FichaSocio(ficha.fechaNacimiento(), ficha.pesoKg(),
                ficha.alturaCm(), ficha.objetivo(), ficha.alergias()));
    }

    static SocioResumen resumen(Socio socio) {
        return new SocioResumen(socio.getId(), identificador(socio), socio.getCorreo(), socio.getNombres(),
                socio.getApellidos(), socio.isActivo(), socio.getSedeId());
    }

    static String identificador(Socio socio) {
        return Identificadores.armar(socio.getCodigo(), Identificadores.primeraPalabra(socio.getNombres()),
                Identificadores.primeraPalabra(socio.getApellidos()));
    }
}
