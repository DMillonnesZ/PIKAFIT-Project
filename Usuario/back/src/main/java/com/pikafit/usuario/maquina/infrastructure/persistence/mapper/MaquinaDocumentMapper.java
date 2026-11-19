package com.pikafit.usuario.maquina.infrastructure.persistence.mapper;

import com.pikafit.usuario.maquina.domain.model.Maquina;
import com.pikafit.usuario.maquina.infrastructure.persistence.document.MaquinaDocument;
import java.util.List;
import org.bson.types.ObjectId;

/** Traduce el documento de Mongo al modelo del dominio (los ids de Mongo pasan a texto). */
public final class MaquinaDocumentMapper {

    private MaquinaDocumentMapper() {
    }

    public static Maquina aDominio(MaquinaDocument documento) {
        return new Maquina(
                texto(documento.getId()),
                documento.getCodigo(),
                documento.getNombre(),
                documento.getMarca(),
                texto(documento.getCategoriaId()),
                textos(documento.getGruposIds()),
                documento.getImpacto(),
                texto(documento.getSedeId()),
                documento.getEstado(),
                documento.getFoto(),
                documento.getQrToken(),
                documento.isEliminada());
    }

    static String texto(ObjectId id) {
        return id == null ? null : id.toHexString();
    }

    static List<String> textos(List<ObjectId> ids) {
        return ids == null ? List.of() : ids.stream().map(ObjectId::toHexString).toList();
    }
}
