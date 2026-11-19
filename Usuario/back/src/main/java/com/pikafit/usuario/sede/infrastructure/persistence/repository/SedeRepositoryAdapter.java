package com.pikafit.usuario.sede.infrastructure.persistence.repository;

import com.pikafit.usuario.sede.domain.model.Sede;
import com.pikafit.usuario.sede.domain.repository.SedeRepository;
import com.pikafit.usuario.sede.infrastructure.persistence.mapper.SedeDocumentMapper;
import java.util.List;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

/** Adaptador: cumple el puerto SedeRepository leyendo la colección "sedes" de MongoDB. */
@Component
class SedeRepositoryAdapter implements SedeRepository {

    private final SedeMongoRepository sedes;

    SedeRepositoryAdapter(SedeMongoRepository sedes) {
        this.sedes = sedes;
    }

    @Override
    public Optional<Sede> porId(String id) {
        return id == null || !ObjectId.isValid(id) ? Optional.empty()
                : sedes.findByIdAndEliminadaFalse(new ObjectId(id)).map(SedeDocumentMapper::aDominio);
    }

    @Override
    public List<Sede> activas() {
        return sedes.findByActivaTrueAndEliminadaFalse().stream().map(SedeDocumentMapper::aDominio).toList();
    }
}
