package com.pikafit.usuario.sede.application.service;

import com.pikafit.usuario.sede.api.HorarioSede;
import com.pikafit.usuario.sede.api.SedeConsulta;
import com.pikafit.usuario.sede.api.SedeResumen;
import com.pikafit.usuario.sede.api.UbicacionSede;
import com.pikafit.usuario.sede.domain.model.Sede;
import com.pikafit.usuario.sede.domain.repository.SedeRepository;
import com.pikafit.usuario.shared.util.Identificadores;
import java.time.Clock;
import java.time.LocalTime;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Implementa el contrato público de Sedes para los demás módulos. */
@Service
class SedeConsultaService implements SedeConsulta {

    private final SedeRepository sedes;
    private final Clock reloj;

    SedeConsultaService(SedeRepository sedes, Clock reloj) {
        this.sedes = sedes;
        this.reloj = reloj;
    }

    @Override
    public Optional<SedeResumen> porId(String id) {
        return sedes.porId(id).map(sede -> new SedeResumen(sede.getId(),
                Identificadores.armar(sede.getCodigo(), sede.getNombre()), sede.getNombre()));
    }

    @Override
    public Optional<UbicacionSede> ubicacion(String id) {
        return sedes.porId(id).map(sede -> new UbicacionSede(sede.getNombre(), sede.getLatitud(), sede.getLongitud()));
    }

    @Override
    public Optional<HorarioSede> horario(String id) {
        return sedes.porId(id).map((Sede sede) -> new HorarioSede(sede.getNombre(), sede.horarioTexto(),
                sede.abiertaA(LocalTime.now(reloj))));
    }
}
