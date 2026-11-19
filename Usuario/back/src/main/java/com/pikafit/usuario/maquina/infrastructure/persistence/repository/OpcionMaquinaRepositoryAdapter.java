package com.pikafit.usuario.maquina.infrastructure.persistence.repository;

import com.pikafit.usuario.maquina.domain.model.OpcionMaquina;
import com.pikafit.usuario.maquina.domain.repository.OpcionMaquinaRepository;
import com.pikafit.usuario.maquina.infrastructure.persistence.mapper.OpcionMaquinaDocumentMapper;
import java.util.Collection;
import java.util.List;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

/** Adaptador: cumple el puerto OpcionMaquinaRepository leyendo la colección "opciones_maquina" de MongoDB. */
@Component
class OpcionMaquinaRepositoryAdapter implements OpcionMaquinaRepository {

    private final OpcionMaquinaMongoRepository opciones;

    OpcionMaquinaRepositoryAdapter(OpcionMaquinaMongoRepository opciones) {
        this.opciones = opciones;
    }

    @Override
    public List<OpcionMaquina> porIds(Collection<String> ids) {
        List<ObjectId> validos = ids.stream().filter(ObjectId::isValid).map(ObjectId::new).toList();
        return validos.isEmpty() ? List.of()
                : opciones.findByIdIn(validos).stream().map(OpcionMaquinaDocumentMapper::aDominio).toList();
    }
}
