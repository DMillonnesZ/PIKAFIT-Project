package com.pikafit.usuario.clinica.infrastructure.persistence.repository;

import com.pikafit.usuario.clinica.domain.model.Clinica;
import com.pikafit.usuario.clinica.domain.repository.ClinicaRepository;
import com.pikafit.usuario.clinica.infrastructure.persistence.mapper.ClinicaDocumentMapper;
import java.util.List;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

/** Adaptador: cumple el puerto ClinicaRepository leyendo la colección "clinicas" de MongoDB. */
@Component
class ClinicaRepositoryAdapter implements ClinicaRepository {

    private final ClinicaMongoRepository clinicas;

    ClinicaRepositoryAdapter(ClinicaMongoRepository clinicas) {
        this.clinicas = clinicas;
    }

    @Override
    public List<Clinica> disponibles() {
        return clinicas.findByActivaTrueAndEliminadaFalse().stream().map(ClinicaDocumentMapper::aDominio).toList();
    }

    @Override
    public Optional<Clinica> disponiblePorCodigo(String codigo) {
        return clinicas.findByCodigoAndActivaTrueAndEliminadaFalse(codigo).map(ClinicaDocumentMapper::aDominio);
    }

    @Override
    public Optional<Clinica> porId(String id) {
        if (id == null || !ObjectId.isValid(id)) {
            return Optional.empty();
        }
        return clinicas.findById(new ObjectId(id)).map(ClinicaDocumentMapper::aDominio);
    }
}
