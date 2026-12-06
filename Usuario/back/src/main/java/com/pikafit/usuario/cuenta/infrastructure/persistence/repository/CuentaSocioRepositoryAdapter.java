package com.pikafit.usuario.cuenta.infrastructure.persistence.repository;

import com.pikafit.usuario.cuenta.domain.model.CuentaSocio;
import com.pikafit.usuario.cuenta.domain.repository.CuentaSocioRepository;
import com.pikafit.usuario.cuenta.infrastructure.persistence.mapper.CuentaDocumentMapper;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Component;

/** Adaptador: cumple el puerto CuentaSocioRepository sobre la colección "cuentas_socio" de MongoDB. */
@Component
class CuentaSocioRepositoryAdapter implements CuentaSocioRepository {

    private final CuentaSocioMongoRepository cuentas;

    CuentaSocioRepositoryAdapter(CuentaSocioMongoRepository cuentas) {
        this.cuentas = cuentas;
    }

    @Override
    public Optional<CuentaSocio> porId(String id) {
        return id == null || !ObjectId.isValid(id) ? Optional.empty()
                : cuentas.findById(new ObjectId(id)).map(CuentaDocumentMapper::aDominio);
    }

    @Override
    public Optional<CuentaSocio> porSocio(String socioId) {
        return socioId == null || !ObjectId.isValid(socioId) ? Optional.empty()
                : cuentas.findBySocioId(new ObjectId(socioId)).map(CuentaDocumentMapper::aDominio);
    }

    @Override
    public Optional<CuentaSocio> porGoogle(String googleSub) {
        return cuentas.findByGoogleSub(googleSub).map(CuentaDocumentMapper::aDominio);
    }

    @Override
    public CuentaSocio guardar(CuentaSocio cuenta) {
        return CuentaDocumentMapper.aDominio(cuentas.save(CuentaDocumentMapper.aDocumento(cuenta)));
    }
}
