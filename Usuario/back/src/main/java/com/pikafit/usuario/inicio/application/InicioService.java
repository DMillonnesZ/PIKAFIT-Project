package com.pikafit.usuario.inicio.application;

import com.pikafit.usuario.comunicado.api.ComunicadoConsulta;
import com.pikafit.usuario.comunicado.api.ComunicadoResumen;
import com.pikafit.usuario.membresia.api.MembresiaActual;
import com.pikafit.usuario.membresia.api.MembresiaConsulta;
import com.pikafit.usuario.resultado.api.EstadoResultados;
import com.pikafit.usuario.resultado.api.ResultadosConsulta;
import com.pikafit.usuario.sede.api.HorarioSede;
import com.pikafit.usuario.sede.api.SedeConsulta;
import com.pikafit.usuario.shared.exception.SesionInvalidaException;
import com.pikafit.usuario.socio.api.SocioConsulta;
import com.pikafit.usuario.socio.api.SocioResumen;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class InicioService {

    static final int COMUNICADOS_EN_INICIO = 3;

    private final SocioConsulta socios;
    private final MembresiaConsulta membresias;
    private final SedeConsulta sedes;
    private final ResultadosConsulta resultados;
    private final ComunicadoConsulta comunicados;

    InicioService(SocioConsulta socios, MembresiaConsulta membresias, SedeConsulta sedes,
                  ResultadosConsulta resultados, ComunicadoConsulta comunicados) {
        this.socios = socios;
        this.membresias = membresias;
        this.sedes = sedes;
        this.resultados = resultados;
        this.comunicados = comunicados;
    }

    public Inicio de(String socioId) {
        SocioResumen socio = socios.porId(socioId).orElseThrow(SesionInvalidaException::new);
        String primerNombre = socio.nombres().strip().split("\\s+")[0];
        return new Inicio(
                "Hola, " + primerNombre,
                membresias.actual(socioId).orElse(null),
                sedes.horario(socio.sedeId()).orElse(null),
                resultados.estado(socioId),
                comunicados.recientes(socio.sedeId(), COMUNICADOS_EN_INICIO));
    }

    public record Inicio(String saludo, MembresiaActual membresia, HorarioSede sede, EstadoResultados resultados,
                         List<ComunicadoResumen> comunicados) {
    }
}
