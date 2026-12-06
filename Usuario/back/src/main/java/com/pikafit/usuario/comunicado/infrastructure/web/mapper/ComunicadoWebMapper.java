package com.pikafit.usuario.comunicado.infrastructure.web.mapper;

import com.pikafit.usuario.comunicado.domain.model.Comunicado;
import com.pikafit.usuario.comunicado.infrastructure.web.dto.response.ComunicadoResponse;
import com.pikafit.usuario.shared.web.ArchivosPanel;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Component;

/** Convierte lo que devuelven los casos de uso en el JSON que recibe la app (y nada más). */
@Component
public class ComunicadoWebMapper {

    private final ArchivosPanel archivos;
    private final Clock reloj;

    ComunicadoWebMapper(ArchivosPanel archivos, Clock reloj) {
        this.archivos = archivos;
        this.reloj = reloj;
    }

    public ComunicadoResponse respuesta(Comunicado comunicado) {
        return new ComunicadoResponse(
                comunicado.identificador(),
                comunicado.getTitulo(),
                comunicado.getMensaje(),
                comunicado.getTipo(),
                comunicado.tipoTexto(),
                archivos.url("comunicados", comunicado.getFoto()),
                comunicado.getFechaPublicacion() == null ? null
                        : comunicado.getFechaPublicacion().truncatedTo(ChronoUnit.SECONDS).toString(),
                comunicado.fechaTexto(reloj.getZone()),
                comunicado.paraTodasLasSedes());
    }
}
