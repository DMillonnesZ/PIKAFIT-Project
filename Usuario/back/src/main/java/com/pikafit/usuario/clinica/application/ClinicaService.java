package com.pikafit.usuario.clinica.application;

import com.pikafit.usuario.clinica.domain.Clinica;
import com.pikafit.usuario.clinica.domain.ClinicaRepository;
import com.pikafit.usuario.clinica.domain.Coordenadas;
import com.pikafit.usuario.clinica.domain.Guia;
import com.pikafit.usuario.clinica.domain.Horario;
import com.pikafit.usuario.parametro.api.Parametro;
import com.pikafit.usuario.parametro.api.ParametroConsulta;
import com.pikafit.usuario.sede.api.SedeConsulta;
import com.pikafit.usuario.sede.api.UbicacionSede;
import com.pikafit.usuario.shared.exception.DatosInvalidosException;
import com.pikafit.usuario.shared.exception.NoEncontradoException;
import com.pikafit.usuario.shared.util.Identificadores;
import com.pikafit.usuario.socio.api.SocioConsulta;
import com.pikafit.usuario.socio.api.SocioResumen;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;

/**
 * Clínicas afiliadas para el socio. Las distancias se calculan aquí (son pocas clínicas) desde su GPS o, si no lo
 * comparte, desde su sede. El radio y la cantidad máxima son parámetros del panel.
 */
@Service
public class ClinicaService {

    static final String CLINICA_NO_DISPONIBLE = "La clínica no existe o ya no está disponible.";
    private static final Collator ORDEN_ALFABETICO = Collator.getInstance(Locale.forLanguageTag("es-PE"));

    private final ClinicaRepository clinicas;
    private final SocioConsulta socios;
    private final SedeConsulta sedes;
    private final ParametroConsulta parametros;
    private final Clock reloj;

    ClinicaService(ClinicaRepository clinicas, SocioConsulta socios, SedeConsulta sedes, ParametroConsulta parametros,
                   Clock reloj) {
        this.clinicas = clinicas;
        this.socios = socios;
        this.sedes = sedes;
        this.parametros = parametros;
        this.reloj = reloj;
    }

    /** Las clínicas más cercanas dentro del radio, de la más cercana a la más lejana. */
    public ClinicasCercanas cercanas(String socioId, Double latitud, Double longitud) {
        Optional<Coordenadas> gps = coordenadas(latitud, longitud);
        int radio = parametros.valor(Parametro.CLINICAS_RADIO_KM);
        int maximo = parametros.valor(Parametro.CLINICAS_MAXIMO);
        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<Clinica> disponibles = clinicas.findByActivaTrueAndEliminadaFalse();

        if (gps.isPresent()) {
            List<ClinicaCercana> lista = dentroDelRadio(disponibles, gps.get(), radio, maximo, ahora);
            String mensaje = lista.isEmpty()
                    ? "No hay clínicas afiliadas a menos de " + radio + " km de tu ubicación. Consulta en tu sede."
                    : "Clínicas afiliadas a menos de " + radio + " km de tu ubicación.";
            return new ClinicasCercanas(OrigenBusqueda.UBICACION, radio, mensaje, lista);
        }

        Optional<UbicacionSede> sede = socios.porId(socioId).map(SocioResumen::sedeId).flatMap(sedes::ubicacion)
                .filter(UbicacionSede::tieneCoordenadas);
        if (sede.isPresent()) {
            Coordenadas origen = new Coordenadas(sede.get().latitud(), sede.get().longitud());
            List<ClinicaCercana> lista = dentroDelRadio(disponibles, origen, radio, maximo, ahora);
            String mensaje = lista.isEmpty()
                    ? "No hay clínicas afiliadas a menos de " + radio + " km de tu sede " + sede.get().nombre()
                    + ". Consulta en tu sede."
                    : "Clínicas afiliadas cerca de tu sede " + sede.get().nombre()
                    + ". Activa tu ubicación para ver las más cercanas a ti.";
            return new ClinicasCercanas(OrigenBusqueda.SEDE, radio, mensaje, lista);
        }

        List<ClinicaCercana> lista = disponibles.stream()
                .sorted(Comparator.comparing(Clinica::getNombre, ORDEN_ALFABETICO))
                .limit(maximo)
                .map(clinica -> new ClinicaCercana(clinica, null, Horario.abierta(clinica.getHorario(), ahora)))
                .toList();
        String mensaje = lista.isEmpty() ? "Aún no hay clínicas afiliadas disponibles. Consulta en tu sede."
                : "Clínicas afiliadas al gimnasio. Activa tu ubicación para ver las más cercanas a ti.";
        return new ClinicasCercanas(OrigenBusqueda.SIN_UBICACION, radio, mensaje, lista);
    }

    /** El detalle de una clínica disponible; con la ubicación del socio incluye la distancia. */
    public DetalleClinica detalle(String identificador, Double latitud, Double longitud) {
        Optional<Coordenadas> gps = coordenadas(latitud, longitud);
        Clinica clinica = Identificadores.extraerCodigo(identificador)
                .flatMap(clinicas::findByCodigoAndActivaTrueAndEliminadaFalse)
                .orElseThrow(() -> new NoEncontradoException(CLINICA_NO_DISPONIBLE));
        Double distancia = gps.flatMap(origen -> clinica.coordenadas().map(origen::distanciaKm)).orElse(null);
        return new DetalleClinica(
                clinica,
                Horario.resumen(clinica.getHorario()),
                Horario.abierta(clinica.getHorario(), LocalDateTime.now(reloj)),
                Guia.de(clinica),
                mapaUrl(clinica),
                distancia);
    }

    private static List<ClinicaCercana> dentroDelRadio(List<Clinica> disponibles, Coordenadas origen, int radio,
                                                       int maximo, LocalDateTime ahora) {
        return disponibles.stream()
                .flatMap(clinica -> clinica.coordenadas().stream()
                        .map(punto -> new ClinicaCercana(clinica, origen.distanciaKm(punto),
                                Horario.abierta(clinica.getHorario(), ahora))))
                .filter(cercana -> cercana.distanciaKm() <= radio)
                .sorted(Comparator.comparingDouble(ClinicaCercana::distanciaKm))
                .limit(maximo)
                .toList();
    }

    /** Ruta en Google Maps hasta el punto marcado; sin punto, busca la dirección. Sirve en Android y en la web. */
    static String mapaUrl(Clinica clinica) {
        return clinica.coordenadas()
                .map(punto -> "https://www.google.com/maps/dir/?api=1&destination=" + punto.latitud() + ","
                        + punto.longitud())
                .orElseGet(() -> "https://www.google.com/maps/search/?api=1&query=" + URLEncoder.encode(
                        Stream.of(clinica.getDireccion(), clinica.getDistrito(), clinica.getProvincia())
                                .filter(parte -> parte != null && !parte.isBlank())
                                .collect(Collectors.joining(", ")),
                        StandardCharsets.UTF_8));
    }

    /** La ubicación del celular es opcional, pero si llega, llegan las dos coordenadas y dentro de rango. */
    private static Optional<Coordenadas> coordenadas(Double latitud, Double longitud) {
        if (latitud == null && longitud == null) {
            return Optional.empty();
        }
        if (latitud == null || longitud == null) {
            throw new DatosInvalidosException("ubicacion", "Envía la latitud y la longitud juntas.");
        }
        if (latitud < -90 || latitud > 90 || longitud < -180 || longitud > 180
                || latitud.isNaN() || longitud.isNaN()) {
            throw new DatosInvalidosException("ubicacion", "La ubicación no es válida.");
        }
        return Optional.of(new Coordenadas(latitud, longitud));
    }
}
