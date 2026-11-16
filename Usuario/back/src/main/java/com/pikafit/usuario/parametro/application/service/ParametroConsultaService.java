package com.pikafit.usuario.parametro.application.service;

import com.pikafit.usuario.parametro.api.Parametro;
import com.pikafit.usuario.parametro.api.ParametroConsulta;
import com.pikafit.usuario.parametro.domain.repository.ParametroRepository;
import org.springframework.stereotype.Service;

/** Se lee en cada consulta: un cambio en el panel rige de inmediato en la app. */
@Service
class ParametroConsultaService implements ParametroConsulta {

    private final ParametroRepository parametros;

    ParametroConsultaService(ParametroRepository parametros) {
        this.parametros = parametros;
    }

    @Override
    public int valor(Parametro parametro) {
        return parametros.valorGuardado(parametro.clave()).orElse(parametro.porDefecto());
    }
}
