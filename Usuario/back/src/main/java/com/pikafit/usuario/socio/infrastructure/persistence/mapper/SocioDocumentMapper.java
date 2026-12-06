package com.pikafit.usuario.socio.infrastructure.persistence.mapper;

import com.pikafit.usuario.shared.util.FechasPanel;
import com.pikafit.usuario.socio.domain.model.Socio;
import com.pikafit.usuario.socio.infrastructure.persistence.document.SocioDocument;
import org.bson.types.ObjectId;

/** Traduce el documento de Mongo al modelo del dominio (los ids de Mongo pasan a texto). */
public final class SocioDocumentMapper {

    private SocioDocumentMapper() {
    }

    public static Socio aDominio(SocioDocument documento) {
        return new Socio(
                texto(documento.getId()),
                documento.getCodigo(),
                documento.getNombres(),
                documento.getApellidos(),
                documento.getDni(),
                documento.getCorreo(),
                documento.getTelefono(),
                documento.isActivo(),
                texto(documento.getSedeId()),
                texto(documento.getPlanId()),
                documento.getPlanNombre(),
                FechasPanel.dia(documento.getFechaInicio()),
                FechasPanel.dia(documento.getFechaFin()));
    }

    static String texto(ObjectId id) {
        return id == null ? null : id.toHexString();
    }
}
