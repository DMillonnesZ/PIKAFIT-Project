package com.pikafit.usuario.clinica.infrastructure.persistence.mapper;

import com.pikafit.usuario.clinica.domain.model.Clinica;
import com.pikafit.usuario.clinica.domain.model.DiaHorario;
import com.pikafit.usuario.clinica.infrastructure.persistence.document.ClinicaDocument;
import java.util.List;
import org.bson.types.ObjectId;

/** Traduce el documento de Mongo al modelo del dominio (los ids de Mongo pasan a texto). */
public final class ClinicaDocumentMapper {

    private ClinicaDocumentMapper() {
    }

    public static Clinica aDominio(ClinicaDocument documento) {
        return new Clinica(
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
                documento.getCorreo(),
                horario(documento.getHorario()),
                documento.getRequisitos(),
                documento.getFoto(),
                documento.isActiva(),
                documento.isEliminada());
    }

    static String texto(ObjectId id) {
        return id == null ? null : id.toHexString();
    }

    private static List<DiaHorario> horario(List<ClinicaDocument.DiaDocument> dias) {
        return dias == null ? List.of() : dias.stream()
                .map(dia -> new DiaHorario(dia.dia(), dia.abierto(), dia.apertura(), dia.cierre())).toList();
    }
}
