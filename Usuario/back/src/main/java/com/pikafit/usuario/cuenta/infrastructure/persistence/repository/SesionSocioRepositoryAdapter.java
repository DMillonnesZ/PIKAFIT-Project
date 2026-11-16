package com.pikafit.usuario.cuenta.infrastructure.persistence.repository;

import com.pikafit.usuario.cuenta.domain.model.SesionSocio;
import com.pikafit.usuario.cuenta.domain.repository.SesionSocioRepository;
import com.pikafit.usuario.cuenta.infrastructure.persistence.document.SesionSocioDocument;
import com.pikafit.usuario.cuenta.infrastructure.persistence.mapper.CuentaDocumentMapper;
import java.time.Instant;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

/** Adaptador: cumple el puerto SesionSocioRepository sobre la colección "sesiones_socio" de MongoDB. */
@Component
class SesionSocioRepositoryAdapter implements SesionSocioRepository {

    private final SesionSocioMongoRepository sesiones;
    private final MongoTemplate mongo;

    SesionSocioRepositoryAdapter(SesionSocioMongoRepository sesiones, MongoTemplate mongo) {
        this.sesiones = sesiones;
        this.mongo = mongo;
    }

    @Override
    public SesionSocio guardar(SesionSocio sesion) {
        return CuentaDocumentMapper.aDominio(sesiones.save(CuentaDocumentMapper.aDocumento(sesion)));
    }

    @Override
    public Optional<SesionSocio> porTokenHash(String tokenHash) {
        return sesiones.findByTokenHash(tokenHash).map(CuentaDocumentMapper::aDominio);
    }

    @Override
    public void revocarTodas(String cuentaId, Instant ahora) {
        if (cuentaId == null || !ObjectId.isValid(cuentaId)) {
            return;
        }
        mongo.updateMulti(
                Query.query(Criteria.where("cuenta_id").is(new ObjectId(cuentaId)).and("revocada_en").isNull()),
                Update.update("revocada_en", ahora),
                SesionSocioDocument.class);
    }
}
