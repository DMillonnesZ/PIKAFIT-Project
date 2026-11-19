package com.pikafit.usuario.maquina.infrastructure.persistence.mapper;

import com.pikafit.usuario.maquina.domain.model.OpcionMaquina;
import com.pikafit.usuario.maquina.infrastructure.persistence.document.OpcionMaquinaDocument;
import org.bson.types.ObjectId;

/** Traduce el documento de Mongo al modelo del dominio (los ids de Mongo pasan a texto). */
public final class OpcionMaquinaDocumentMapper {

    private OpcionMaquinaDocumentMapper() {
    }

    public static OpcionMaquina aDominio(OpcionMaquinaDocument documento) {
        return new OpcionMaquina(
                texto(documento.getId()),
                documento.getCodigo(),
                documento.getTipo(),
                documento.getNombre(),
                documento.getOrden());
    }

    static String texto(ObjectId id) {
        return id == null ? null : id.toHexString();
    }
}
