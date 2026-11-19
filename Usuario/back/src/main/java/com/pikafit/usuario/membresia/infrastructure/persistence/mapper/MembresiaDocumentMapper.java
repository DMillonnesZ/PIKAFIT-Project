package com.pikafit.usuario.membresia.infrastructure.persistence.mapper;

import com.pikafit.usuario.membresia.domain.model.Membresia;
import com.pikafit.usuario.membresia.infrastructure.persistence.document.MembresiaDocument;
import com.pikafit.usuario.shared.util.FechasPanel;
import org.bson.types.ObjectId;

/** Traduce el documento de Mongo al modelo del dominio (los ids de Mongo pasan a texto). */
public final class MembresiaDocumentMapper {

    private MembresiaDocumentMapper() {
    }

    public static Membresia aDominio(MembresiaDocument documento) {
        return new Membresia(
                texto(documento.getId()),
                texto(documento.getSocioId()),
                documento.getPlanNombre(),
                documento.getDuracion(),
                documento.getUnidadDuracion(),
                documento.getPrecio(),
                FechasPanel.dia(documento.getFechaInicio()),
                FechasPanel.dia(documento.getFechaFin()),
                documento.getTipo());
    }

    static String texto(ObjectId id) {
        return id == null ? null : id.toHexString();
    }
}
