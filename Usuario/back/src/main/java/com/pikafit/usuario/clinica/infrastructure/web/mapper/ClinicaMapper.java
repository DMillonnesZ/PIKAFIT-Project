package com.pikafit.usuario.clinica.infrastructure.web.mapper;

import com.pikafit.usuario.clinica.application.dto.ClinicaCercana;
import com.pikafit.usuario.clinica.application.dto.ClinicasCercanas;
import com.pikafit.usuario.clinica.application.dto.DetalleClinica;
import com.pikafit.usuario.clinica.domain.model.Clinica;
import com.pikafit.usuario.clinica.domain.model.Coordenadas;
import com.pikafit.usuario.clinica.domain.service.Horario;
import com.pikafit.usuario.clinica.infrastructure.web.dto.response.ClinicaResumenResponse;
import com.pikafit.usuario.clinica.infrastructure.web.dto.response.ClinicasCercanasResponse;
import com.pikafit.usuario.clinica.infrastructure.web.dto.response.DetalleClinicaResponse;
import com.pikafit.usuario.shared.util.Identificadores;
import com.pikafit.usuario.shared.web.ArchivosPanel;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class ClinicaMapper {

    private final ArchivosPanel archivos;

    ClinicaMapper(ArchivosPanel archivos) {
        this.archivos = archivos;
    }

    public ClinicasCercanasResponse respuesta(ClinicasCercanas resultado) {
        return new ClinicasCercanasResponse(
                resultado.origen().name().toLowerCase(Locale.ROOT),
                resultado.radioKm(),
                resultado.mensaje(),
                resultado.clinicas().stream().map(this::resumen).toList());
    }

    public DetalleClinicaResponse respuesta(DetalleClinica detalle) {
        Clinica clinica = detalle.clinica();
        return new DetalleClinicaResponse(
                identificador(clinica),
                clinica.getNombre(),
                clinica.getDescripcion(),
                clinica.getDireccion(),
                clinica.getDistrito(),
                clinica.getProvincia(),
                clinica.getDepartamento(),
                clinica.getLatitud(),
                clinica.getLongitud(),
                clinica.getTelefono(),
                clinica.getCorreo(),
                foto(clinica),
                clinica.getHorario().stream()
                        .map(dia -> new DetalleClinicaResponse.DiaResponse(dia.dia(),
                                Horario.NOMBRES.getOrDefault(dia.dia(), dia.dia()), dia.abierto(),
                                dia.abierto() ? dia.apertura() : null, dia.abierto() ? dia.cierre() : null))
                        .toList(),
                detalle.horarioResumen(),
                detalle.abiertaAhora(),
                detalle.guia(),
                detalle.mapaUrl(),
                redondear(detalle.distanciaKm()),
                detalle.distanciaKm() == null ? null : Coordenadas.texto(detalle.distanciaKm()));
    }

    private ClinicaResumenResponse resumen(ClinicaCercana cercana) {
        Clinica clinica = cercana.clinica();
        return new ClinicaResumenResponse(
                identificador(clinica),
                clinica.getNombre(),
                clinica.getDireccion(),
                clinica.getDistrito(),
                clinica.getLatitud(),
                clinica.getLongitud(),
                redondear(cercana.distanciaKm()),
                cercana.distanciaKm() == null ? null : Coordenadas.texto(cercana.distanciaKm()),
                Horario.resumen(clinica.getHorario()),
                cercana.abiertaAhora(),
                foto(clinica));
    }

    private static String identificador(Clinica clinica) {
        return Identificadores.armar(clinica.getCodigo(), clinica.getNombre());
    }

    private String foto(Clinica clinica) {
        return archivos.url("clinicas", clinica.getFoto());
    }

    private static Double redondear(Double km) {
        return km == null ? null : Math.round(km * 10) / 10.0;
    }
}
