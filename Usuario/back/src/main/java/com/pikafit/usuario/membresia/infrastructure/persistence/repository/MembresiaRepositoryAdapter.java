package com.pikafit.usuario.membresia.infrastructure.persistence.repository;

import com.pikafit.usuario.membresia.domain.model.Membresia;
import com.pikafit.usuario.membresia.domain.repository.MembresiaRepository;
import com.pikafit.usuario.membresia.infrastructure.persistence.mapper.MembresiaDocumentMapper;
import java.util.List;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

/** Adaptador: cumple el puerto MembresiaRepository leyendo la colección "membresias" de MongoDB. */
@Component
class MembresiaRepositoryAdapter implements MembresiaRepository {

    private final MembresiaMongoRepository membresias;

    MembresiaRepositoryAdapter(MembresiaMongoRepository membresias) {
        this.membresias = membresias;
    }

    @Override
    public List<Membresia> delSocio(String socioId) {
        return socioId == null || !ObjectId.isValid(socioId) ? List.of()
                : membresias.findBySocioIdOrderByFechaInicioDesc(new ObjectId(socioId)).stream()
                        .map(MembresiaDocumentMapper::aDominio).toList();
    }
}
