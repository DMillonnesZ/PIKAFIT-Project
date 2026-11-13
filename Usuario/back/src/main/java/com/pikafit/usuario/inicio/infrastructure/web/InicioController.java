package com.pikafit.usuario.inicio.infrastructure.web;

import com.pikafit.usuario.inicio.application.InicioService;
import com.pikafit.usuario.inicio.application.InicioService.Inicio;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.web.ArchivosPanel;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Locale;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Inicio", description = "Pantalla principal de la app")
@RestController
@RequestMapping("/api/v1/inicio")
class InicioController {

    private final InicioService inicio;
    private final ArchivosPanel archivos;

    InicioController(InicioService inicio, ArchivosPanel archivos) {
        this.inicio = inicio;
        this.archivos = archivos;
    }

    @Operation(summary = "Inicio", description = "Saludo, membresía, mi sede, mis resultados y los últimos "
            + "comunicados en una sola petición.")
    @GetMapping
    InicioResponse ver(@AuthenticationPrincipal SocioAutenticado socio) {
        Inicio datos = inicio.de(socio.socioId());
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
