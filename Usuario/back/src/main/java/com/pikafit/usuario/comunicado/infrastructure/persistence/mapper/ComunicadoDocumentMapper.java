package com.pikafit.usuario.comunicado.infrastructure.persistence.mapper;

import com.pikafit.usuario.comunicado.domain.model.Comunicado;
import com.pikafit.usuario.comunicado.infrastructure.persistence.document.ComunicadoDocument;
import org.bson.types.ObjectId;

/** Traduce el documento de Mongo al modelo del dominio (los ids de Mongo pasan a texto). */
public final class ComunicadoDocumentMapper {

    private ComunicadoDocumentMapper() {
    }

    public static Comunicado aDominio(ComunicadoDocument documento) {
        return new Comunicado(
                texto(documento.getId()),
                documento.getCodigo(),
                documento.getTitulo(),
                documento.getMensaje(),
                documento.getTipo(),
                documento.getFoto(),
                texto(documento.getSedeId()),
                documento.getFechaPublicacion());
    }

    static String texto(ObjectId id) {
        return id == null ? null : id.toHexString();
    }
}
