package com.pikafit.usuario.clinica.infrastructure.web.mapper;

import com.pikafit.usuario.clinica.application.dto.ClinicaCercana;
import com.pikafit.usuario.clinica.application.dto.ClinicasCercanas;
import com.pikafit.usuario.clinica.application.dto.ComoLlegar;
import com.pikafit.usuario.clinica.application.dto.DetalleClinica;
import com.pikafit.usuario.clinica.domain.model.Clinica;
import com.pikafit.usuario.clinica.domain.model.Coordenadas;
import com.pikafit.usuario.clinica.domain.service.Horario;
import com.pikafit.usuario.clinica.domain.service.Indicaciones;
import com.pikafit.usuario.clinica.infrastructure.web.dto.response.ClinicaResumenResponse;
import com.pikafit.usuario.clinica.infrastructure.web.dto.response.ClinicasCercanasResponse;
import com.pikafit.usuario.clinica.infrastructure.web.dto.response.ComoLlegarResponse;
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

    public ComoLlegarResponse respuesta(ComoLlegar ruta) {
        Clinica clinica = ruta.clinica();
        String direccionClinica = clinica.getDistrito() == null || clinica.getDistrito().isBlank()
                ? clinica.getDireccion() : clinica.getDireccion() + ", " + clinica.getDistrito();
        return new ComoLlegarResponse(
                ruta.origen().name().toLowerCase(Locale.ROOT),
                new ComoLlegarResponse.Punto(ruta.origenNombre(), null, ruta.desde().latitud(),
                        ruta.desde().longitud()),
                new ComoLlegarResponse.Punto(clinica.getNombre(), direccionClinica, ruta.hasta().latitud(),
                        ruta.hasta().longitud()),
                ruta.mensaje(),
                ruta.opciones().stream().map(ClinicaMapper::opcion).toList());
    }

    private static ComoLlegarResponse.OpcionResponse opcion(ComoLlegar.Opcion opcion) {
        return new ComoLlegarResponse.OpcionResponse(
                opcion.modo().clave(),
                opcion.modo().nombre(),
                opcion.disponible(),
                opcion.duracionSegundos() == null ? null : Indicaciones.duracionTexto(opcion.duracionSegundos()),
                opcion.distanciaMetros() == null ? null : Indicaciones.distanciaTexto(opcion.distanciaMetros()),
                opcion.trazo().stream()
                        .map(punto -> new double[] {cinco(punto.latitud()), cinco(punto.longitud())})
                        .toList(),
                opcion.indicaciones().stream()
                        .map(paso -> new ComoLlegarResponse.IndicacionResponse(paso.texto(), paso.distanciaTexto(),
                                paso.icono()))
                        .toList(),
                opcion.mapaUrl(),
                opcion.mensaje());
    }

    /** 5 decimales son ~1 m: de sobra para dibujar y la respuesta pesa menos. */
    private static double cinco(double grado) {
        return Math.round(grado * 100_000) / 100_000.0;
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
