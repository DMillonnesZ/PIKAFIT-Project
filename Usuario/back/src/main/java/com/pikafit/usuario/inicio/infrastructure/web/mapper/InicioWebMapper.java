package com.pikafit.usuario.inicio.infrastructure.web.mapper;

import com.pikafit.usuario.inicio.application.dto.Inicio;
import com.pikafit.usuario.inicio.infrastructure.web.dto.response.InicioResponse;
import com.pikafit.usuario.shared.web.ArchivosPanel;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Convierte lo que reúne el inicio en el JSON que recibe la app (y nada más). */
@Component
public class InicioWebMapper {

    private final ArchivosPanel archivos;

    InicioWebMapper(ArchivosPanel archivos) {
        this.archivos = archivos;
    }

    public InicioResponse respuesta(Inicio datos) {
        return new InicioResponse(
                datos.saludo(),
                datos.membresia() == null ? null : new InicioResponse.MembresiaResponse(datos.membresia().plan(),
                        datos.membresia().estado().name().toLowerCase(Locale.ROOT),
                        datos.membresia().estado().texto(), datos.membresia().detalle(),
                        datos.membresia().mensaje(), datos.membresia().diasRestantes()),
                datos.sede() == null ? null : new InicioResponse.SedeResponse(datos.sede().nombre(),
                        datos.sede().horario(), datos.sede().abiertaAhora()),
                new InicioResponse.ResultadosResponse(
                        datos.resultados().situacion().name().toLowerCase(Locale.ROOT), datos.resultados().mensaje()),
                datos.comunicados().stream()
                        .map(comunicado -> new InicioResponse.ComunicadoResponse(comunicado.identificador(),
                                comunicado.titulo(), comunicado.tipo(), comunicado.tipoTexto(),
                                comunicado.fechaTexto(), archivos.url("comunicados", comunicado.foto())))
                        .toList());
    }
}
