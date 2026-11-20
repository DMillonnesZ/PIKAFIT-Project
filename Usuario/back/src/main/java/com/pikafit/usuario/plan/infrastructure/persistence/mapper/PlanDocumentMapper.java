package com.pikafit.usuario.plan.infrastructure.persistence.mapper;

import com.pikafit.usuario.plan.domain.model.Plan;
import com.pikafit.usuario.plan.infrastructure.persistence.document.PlanDocument;
import org.bson.types.ObjectId;

/** Traduce el documento de Mongo al modelo del dominio (los ids de Mongo pasan a texto). */
public final class PlanDocumentMapper {

    private PlanDocumentMapper() {
    }

    public static Plan aDominio(PlanDocument documento) {
        return new Plan(
                texto(documento.getId()),
                documento.getCodigo(),
                documento.getNombre(),
                documento.getDescripcion(),
                documento.getDuracion(),
                documento.getUnidadDuracion(),
                documento.getPrecio(),
                documento.getBeneficios(),
                documento.getFoto(),
                new Plan.Tarjeta(documento.getTema(), documento.getIcono(), documento.getInsignia(), documento.getNota()),
                documento.isActivo(),
                documento.isEliminado());
    }

    static String texto(ObjectId id) {
        return id == null ? null : id.toHexString();
    }
}
