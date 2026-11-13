package com.pikafit.usuario.socio.application;

import com.pikafit.usuario.shared.util.Identificadores;
import com.pikafit.usuario.socio.api.SocioConsulta;
import com.pikafit.usuario.socio.api.PlanDelSocio;
import com.pikafit.usuario.socio.api.SocioResumen;
import com.pikafit.usuario.shared.util.FechasPanel;
import com.pikafit.usuario.socio.domain.Socio;
import com.pikafit.usuario.socio.domain.SocioRepository;
import java.util.Locale;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;

@Service
class SocioConsultaService implements SocioConsulta {

    private final SocioRepository socios;

    SocioConsultaService(SocioRepository socios) {
        this.socios = socios;
    }

    @Override
    public Optional<SocioResumen> porId(String id) {
        if (id == null || !ObjectId.isValid(id)) {
            return Optional.empty();
        }
        return socios.findById(new ObjectId(id)).map(SocioConsultaService::resumen);
    }

    @Override
    public Optional<SocioResumen> porCorreo(String correo) {
        if (correo == null || correo.isBlank()) {
            return Optional.empty();
        }
        return socios.findByCorreo(correo.strip().toLowerCase(Locale.ROOT)).map(SocioConsultaService::resumen);
    }

    @Override
    public Optional<PlanDelSocio> plan(String id) {
        if (id == null || !ObjectId.isValid(id)) {
            return Optional.empty();
        }
        return socios.findById(new ObjectId(id)).map(socio -> new PlanDelSocio(
                socio.getPlanId() == null ? null : socio.getPlanId().toHexString(), socio.getPlanNombre(),
                FechasPanel.dia(socio.getFechaInicio()), FechasPanel.dia(socio.getFechaFin())));
    }

    static SocioResumen resumen(Socio socio) {
        return new SocioResumen(
                socio.getId().toHexString(),
                identificador(socio),
                socio.getCorreo(),
                socio.getNombres(),
                socio.getApellidos(),
                socio.isActivo(),
                socio.getSedeId() == null ? null : socio.getSedeId().toHexString());
    }

    static String identificador(Socio socio) {
        return Identificadores.armar(socio.getCodigo(), Identificadores.primeraPalabra(socio.getNombres()),
                Identificadores.primeraPalabra(socio.getApellidos()));
    }
}
