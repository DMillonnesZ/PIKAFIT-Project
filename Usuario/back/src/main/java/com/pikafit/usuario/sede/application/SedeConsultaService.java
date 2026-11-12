package com.pikafit.usuario.sede.application;

import com.pikafit.usuario.sede.api.SedeConsulta;
import com.pikafit.usuario.sede.api.SedeResumen;
import com.pikafit.usuario.sede.api.UbicacionSede;
import com.pikafit.usuario.sede.domain.Sede;
import com.pikafit.usuario.sede.domain.SedeRepository;
import com.pikafit.usuario.shared.util.Identificadores;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;

@Service
class SedeConsultaService implements SedeConsulta {

    private final SedeRepository sedes;

    SedeConsultaService(SedeRepository sedes) {
        this.sedes = sedes;
    }

    @Override
    public Optional<SedeResumen> porId(String id) {
        if (id == null || !ObjectId.isValid(id)) {
            return Optional.empty();
        }
        return sedes.findByIdAndEliminadaFalse(new ObjectId(id)).map(SedeConsultaService::resumen);
    }

    @Override
    public Optional<UbicacionSede> ubicacion(String id) {
        if (id == null || !ObjectId.isValid(id)) {
            return Optional.empty();
        }
        return sedes.findByIdAndEliminadaFalse(new ObjectId(id))
                .map(sede -> new UbicacionSede(sede.getNombre(), sede.getLatitud(), sede.getLongitud()));
    }

    private static SedeResumen resumen(Sede sede) {
        return new SedeResumen(sede.getId().toHexString(),
                Identificadores.armar(sede.getCodigo(), sede.getNombre()), sede.getNombre());
    }
}
