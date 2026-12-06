package com.pikafit.usuario.maquina.infrastructure.persistence.repository;

import com.pikafit.usuario.maquina.domain.model.Maquina;
import com.pikafit.usuario.maquina.domain.repository.MaquinaRepository;
import com.pikafit.usuario.maquina.infrastructure.persistence.mapper.MaquinaDocumentMapper;
import java.util.List;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

/** Adaptador: cumple el puerto MaquinaRepository leyendo la colección "maquinas" de MongoDB. */
@Component
class MaquinaRepositoryAdapter implements MaquinaRepository {

    private final MaquinaMongoRepository maquinas;

    MaquinaRepositoryAdapter(MaquinaMongoRepository maquinas) {
        this.maquinas = maquinas;
    }

    @Override
    public List<Maquina> operativasDeSede(String sedeId) {
        return sedeId == null || !ObjectId.isValid(sedeId) ? List.of()
                : maquinas.findBySedeIdAndEstadoAndEliminadaFalse(new ObjectId(sedeId), Maquina.OPERATIVA).stream()
                        .map(MaquinaDocumentMapper::aDominio).toList();
    }

    @Override
    public Optional<Maquina> porQr(String token) {
        return maquinas.findByQrToken(token).map(MaquinaDocumentMapper::aDominio);
    }
}
