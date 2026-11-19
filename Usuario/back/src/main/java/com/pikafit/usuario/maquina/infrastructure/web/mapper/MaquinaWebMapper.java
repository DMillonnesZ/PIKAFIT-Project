package com.pikafit.usuario.maquina.infrastructure.web.mapper;

import com.pikafit.usuario.maquina.application.dto.MaquinaVista;
import com.pikafit.usuario.maquina.application.dto.MaquinasDeLaSede;
import com.pikafit.usuario.maquina.domain.model.Impacto;
import com.pikafit.usuario.maquina.domain.model.Maquina;
import com.pikafit.usuario.maquina.domain.model.OpcionMaquina;
import com.pikafit.usuario.maquina.infrastructure.web.dto.response.MaquinaResponse;
import com.pikafit.usuario.maquina.infrastructure.web.dto.response.MaquinasResponse;
import com.pikafit.usuario.shared.util.Identificadores;
import com.pikafit.usuario.shared.web.ArchivosPanel;
import java.util.List;
import org.springframework.stereotype.Component;

/** Convierte lo que devuelven los casos de uso en el JSON que recibe la app (y nada más). */
@Component
public class MaquinaWebMapper {

    private final ArchivosPanel archivos;

    MaquinaWebMapper(ArchivosPanel archivos) {
        this.archivos = archivos;
    }

    public MaquinasResponse respuesta(MaquinasDeLaSede resultado) {
        return new MaquinasResponse(resultado.maquinas().size(), filtros(resultado.categorias()),
                filtros(resultado.grupos()), resultado.maquinas().stream().map(this::respuesta).toList());
    }

    public MaquinaResponse respuesta(MaquinaVista vista) {
        Maquina maquina = vista.maquina();
        Impacto impacto = Impacto.de(maquina.getImpacto());
        return new MaquinaResponse(
                Identificadores.armar(maquina.getCodigo(), maquina.getNombre()),
                maquina.getNombre(),
                maquina.getMarca(),
                vista.categoria() == null ? null : vista.categoria().getNombre(),
                vista.grupos().stream().map(OpcionMaquina::getNombre).toList(),
                new MaquinaResponse.ImpactoResponse(impacto.codigo(), impacto.texto(), impacto.descripcion()),
                archivos.url("maquinas", maquina.getFoto()));
    }

    private static List<MaquinasResponse.FiltroResponse> filtros(List<OpcionMaquina> opciones) {
        return opciones.stream()
                .map(opcion -> new MaquinasResponse.FiltroResponse(opcion.identificador(),
                        opcion.getNombre()))
                .toList();
    }
}
