package com.pikafit.usuario.sede.infrastructure.persistence.mapper;

import com.pikafit.usuario.sede.domain.model.Sede;
import com.pikafit.usuario.sede.infrastructure.persistence.document.SedeDocument;
import com.pikafit.usuario.shared.util.FechasPanel;
import org.bson.types.ObjectId;

/** Traduce el documento de Mongo al modelo del dominio (los ids de Mongo pasan a texto). */
public final class SedeDocumentMapper {

    private SedeDocumentMapper() {
    }

    public static Sede aDominio(SedeDocument documento) {
        return new Sede(
                texto(documento.getId()),
                documento.getCodigo(),
                documento.getNombre(),
                documento.getDescripcion(),
                documento.getDireccion(),
                documento.getDepartamento(),
                documento.getProvincia(),
                documento.getDistrito(),
                documento.getLatitud(),
                documento.getLongitud(),
                documento.getTelefono(),
                documento.getTelefonoSecundario(),
                documento.getCorreo(),
                FechasPanel.hora(documento.getHoraApertura()),
                FechasPanel.hora(documento.getHoraCierre()),
                documento.getFoto(),
                documento.isActiva(),
                documento.isEliminada(),
                documento.isPrincipal());
    }

    static String texto(ObjectId id) {
        return id == null ? null : id.toHexString();
    }
}
