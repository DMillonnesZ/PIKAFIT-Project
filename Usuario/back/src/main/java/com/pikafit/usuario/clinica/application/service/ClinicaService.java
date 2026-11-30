package com.pikafit.usuario.clinica.application.service;

import com.pikafit.usuario.clinica.application.dto.ClinicaCercana;
import com.pikafit.usuario.clinica.application.dto.ComoLlegar;
import com.pikafit.usuario.clinica.application.dto.ClinicasCercanas;
import com.pikafit.usuario.clinica.application.dto.DetalleClinica;
import com.pikafit.usuario.clinica.application.dto.OrigenBusqueda;
import com.pikafit.usuario.clinica.application.port.ProveedorRutas;
import com.pikafit.usuario.clinica.domain.model.Clinica;
import com.pikafit.usuario.clinica.domain.model.Coordenadas;
import com.pikafit.usuario.clinica.domain.model.ModoViaje;
import com.pikafit.usuario.clinica.domain.model.Ruta;
import com.pikafit.usuario.clinica.domain.repository.ClinicaRepository;
import com.pikafit.usuario.clinica.domain.service.Guia;
import com.pikafit.usuario.clinica.domain.service.Horario;
import com.pikafit.usuario.clinica.domain.service.Indicaciones;
import com.pikafit.usuario.parametro.api.Parametro;
import com.pikafit.usuario.parametro.api.ParametroConsulta;
import com.pikafit.usuario.sede.api.SedeConsulta;
import com.pikafit.usuario.sede.api.UbicacionSede;
import com.pikafit.usuario.shared.exception.DatosInvalidosException;
import com.pikafit.usuario.shared.exception.NoEncontradoException;
import com.pikafit.usuario.shared.exception.OperacionNoPermitidaException;
import com.pikafit.usuario.shared.util.Identificadores;
import com.pikafit.usuario.shared.util.MapasGoogle;
import com.pikafit.usuario.socio.api.SocioConsulta;
import com.pikafit.usuario.socio.api.SocioResumen;
import java.text.Collator;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Clínicas afiliadas para el socio. Las distancias se calculan aquí (son pocas clínicas) desde su GPS o, si no lo
 * comparte, desde su sede. El radio y la cantidad máxima son parámetros del panel.
 */
@Service
public class ClinicaService {

    static final String CLINICA_NO_DISPONIBLE = "La clínica no existe o ya no está disponible.";
    public static final String SIN_ORIGEN = "Activa tu ubicación para ver cómo llegar a la clínica.";
    public static final String SIN_PUNTO =
            "Esta clínica aún no tiene su ubicación en el mapa. Usa su dirección para llegar.";
    static final String RUTA_NO_DISPONIBLE = "No pudimos calcular esta ruta ahora. Ábrela en Google Maps.";
    static final String TRANSPORTE_EN_GOOGLE = "Consulta los buses y el metro que te llevan en Google Maps.";
    private static final Collator ORDEN_ALFABETICO = Collator.getInstance(Locale.forLanguageTag("es-PE"));

    private final ClinicaRepository clinicas;
    private final SocioConsulta socios;
    private final SedeConsulta sedes;
    private final ParametroConsulta parametros;
    private final ProveedorRutas rutas;
    private final Clock reloj;

    ClinicaService(ClinicaRepository clinicas, SocioConsulta socios, SedeConsulta sedes, ParametroConsulta parametros,
                   ProveedorRutas rutas, Clock reloj) {
        this.clinicas = clinicas;
        this.socios = socios;
        this.sedes = sedes;
        this.parametros = parametros;
        this.rutas = rutas;
        this.reloj = reloj;
    }

    /** Las clínicas más cercanas dentro del radio, de la más cercana a la más lejana. */
    public ClinicasCercanas cercanas(String socioId, Double latitud, Double longitud) {
        Optional<Coordenadas> gps = coordenadas(latitud, longitud);
        int radio = parametros.valor(Parametro.CLINICAS_RADIO_KM);
        int maximo = parametros.valor(Parametro.CLINICAS_MAXIMO);
        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<Clinica> disponibles = clinicas.disponibles();

        if (gps.isPresent()) {
            List<ClinicaCercana> lista = dentroDelRadio(disponibles, gps.get(), radio, maximo, ahora);
            String mensaje = lista.isEmpty()
                    ? "No hay clínicas afiliadas a menos de " + radio + " km de tu ubicación. Consulta en tu sede."
                    : "Clínicas afiliadas a menos de " + radio + " km de tu ubicación.";
            return new ClinicasCercanas(OrigenBusqueda.UBICACION, radio, mensaje, lista);
        }

        Optional<UbicacionSede> sede = sedeConPunto(socioId);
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
                .flatMap(clinicas::disponiblePorCodigo)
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

    /**
     * Cómo llegar desde la ubicación del socio (o desde su sede si no la comparte): en auto y a pie con la ruta, el
     * tiempo y las indicaciones; en transporte público, el enlace a Google Maps.
     */
    public ComoLlegar comoLlegar(String socioId, String identificador, Double latitud, Double longitud) {
        Optional<Coordenadas> gps = coordenadas(latitud, longitud);
        Clinica clinica = Identificadores.extraerCodigo(identificador)
                .flatMap(clinicas::disponiblePorCodigo)
                .orElseThrow(() -> new NoEncontradoException(CLINICA_NO_DISPONIBLE));
        Coordenadas hasta = clinica.coordenadas().orElseThrow(() -> new OperacionNoPermitidaException(SIN_PUNTO));

        OrigenBusqueda origen;
        String origenNombre;
        String desdeTexto;
        Coordenadas desde;
        String mensaje;
        if (gps.isPresent()) {
            origen = OrigenBusqueda.UBICACION;
            origenNombre = "Tu ubicación";
            desdeTexto = "Desde tu ubicación";
            desde = gps.get();
            mensaje = "Tiempos aproximados: pueden variar con el tráfico.";
        } else {
            UbicacionSede sede = sedeConPunto(socioId)
                    .orElseThrow(() -> new OperacionNoPermitidaException(SIN_ORIGEN));
            origen = OrigenBusqueda.SEDE;
            origenNombre = sede.nombre();
            desdeTexto = "Desde tu sede";
            desde = new Coordenadas(sede.latitud(), sede.longitud());
            mensaje = "Ruta desde tu sede " + sede.nombre() + ". Activa tu ubicación para verla desde donde estás.";
        }

        List<ComoLlegar.Opcion> opciones = new ArrayList<>();
        for (ModoViaje modo : ModoViaje.values()) {
            String mapa = MapasGoogle.ruta(desde.latitud(), desde.longitud(), hasta.latitud(), hasta.longitud(),
                    modoGoogle(modo));
            Optional<Ruta> ruta = modo == ModoViaje.TRANSPORTE ? Optional.empty()
                    : rutas.calcular(modo, desde, hasta);  // el transporte público solo lo calcula Google Maps
            opciones.add(ruta
                    .map(calculada -> new ComoLlegar.Opcion(modo, true, calculada.distanciaMetros(),
                            calculada.duracionSegundos(), calculada.trazo(),
                            Indicaciones.de(calculada.maniobras(), modo, desdeTexto, clinica.getNombre()),
                            mapa, null))
                    .orElseGet(() -> new ComoLlegar.Opcion(modo, false, null, null, List.of(), List.of(), mapa,
                            modo == ModoViaje.TRANSPORTE ? TRANSPORTE_EN_GOOGLE : RUTA_NO_DISPONIBLE)));
        }
        return new ComoLlegar(clinica, origen, origenNombre, desde, hasta, mensaje, List.copyOf(opciones));
    }

    private static String modoGoogle(ModoViaje modo) {
        return switch (modo) {
            case AUTO -> "driving";
            case TRANSPORTE -> "transit";
            case PIE -> "walking";
        };
    }

    private Optional<UbicacionSede> sedeConPunto(String socioId) {
        return socios.porId(socioId).map(SocioResumen::sedeId).flatMap(sedes::ubicacion)
                .filter(UbicacionSede::tieneCoordenadas);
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

    static String mapaUrl(Clinica clinica) {
        return MapasGoogle.ruta(clinica.getLatitud(), clinica.getLongitud(), clinica.getDireccion(),
                clinica.getDistrito(), clinica.getProvincia());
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
