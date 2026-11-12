package com.pikafit.usuario.clinica.infrastructure.web;

import com.pikafit.usuario.clinica.application.ClinicaCercana;
import com.pikafit.usuario.clinica.application.ClinicasCercanas;
import com.pikafit.usuario.clinica.application.DetalleClinica;
import com.pikafit.usuario.clinica.domain.Clinica;
import com.pikafit.usuario.clinica.domain.Coordenadas;
import com.pikafit.usuario.clinica.domain.Horario;
import com.pikafit.usuario.shared.util.Identificadores;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class ClinicaMapper {

    /** Las fotos las guarda y las sirve el panel (ruta pública /api/v1/archivos/clinicas/<archivo>). */
    private final String urlFotos;

    ClinicaMapper(@Value("${app.archivos.url-base}") String urlBase) {
        this.urlFotos = urlBase.replaceAll("/+$", "") + "/api/v1/archivos/clinicas/";
    }

    ClinicasCercanasResponse respuesta(ClinicasCercanas resultado) {
        return new ClinicasCercanasResponse(
                resultado.origen().name().toLowerCase(Locale.ROOT),
                resultado.radioKm(),
                resultado.mensaje(),
                resultado.clinicas().stream().map(this::resumen).toList());
    }

    DetalleClinicaResponse respuesta(DetalleClinica detalle) {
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
        return clinica.getFoto().isBlank() ? null : urlFotos + clinica.getFoto();
    }

    private static Double redondear(Double km) {
        return km == null ? null : Math.round(km * 10) / 10.0;
    }
}
