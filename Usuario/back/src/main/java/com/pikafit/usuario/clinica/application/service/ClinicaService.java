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
import java.text.Normalizer;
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
 * comparte, desde su sede. Se muestran todas, de la más cercana a la más lejana.
 */
@Service
public class ClinicaService {

    static final String CLINICA_NO_DISPONIBLE = "La clínica no existe o ya no está disponible.";
    public static final String SIN_ORIGEN = "Activa tu ubicación para ver cómo llegar a la clínica.";
    public static final String SIN_PUNTO =
            "Esta clínica aún no tiene su ubicación en el mapa. Usa su dirección para llegar.";
    static final String RUTA_NO_DISPONIBLE = "No pudimos calcular esta ruta ahora. Ábrela en Google Maps.";
    static final String TRANSPORTE_EN_GOOGLE = "Consulta los buses y el metro que te llevan en Google Maps.";
    static final String SIN_CLINICAS = "Aún no hay clínicas afiliadas disponibles. Consulta en tu sede.";
    static final String SIN_COINCIDENCIAS =
            "Ninguna clínica coincide con tu búsqueda. Prueba con otro nombre o distrito.";
    static final String SIN_SERVICIO_AHORA = "Ninguna clínica atiende en este momento. Revisa sus horarios.";
    static final int MAXIMO_BUSQUEDA = 80;
    private static final Collator ORDEN_ALFABETICO = Collator.getInstance(Locale.forLanguageTag("es-PE"));

    private final ClinicaRepository clinicas;
    private final SocioConsulta socios;
    private final SedeConsulta sedes;
    private final ProveedorRutas rutas;
    private final Clock reloj;

    ClinicaService(ClinicaRepository clinicas, SocioConsulta socios, SedeConsulta sedes, ProveedorRutas rutas,
                   Clock reloj) {
        this.clinicas = clinicas;
        this.socios = socios;
        this.sedes = sedes;
        this.rutas = rutas;
        this.reloj = reloj;
    }

    /**
     * Todas las clínicas disponibles, de la más cercana a la más lejana desde el GPS del socio (o desde su sede si no
     * lo comparte). Las que aún no tienen su punto en el mapa van al final, por nombre. Con "buscar", solo las que
     * coinciden por nombre, distrito o dirección (sin importar tildes ni mayúsculas); con "conServicio", solo las que
     * atienden en este momento según su horario.
     */
    public ClinicasCercanas cercanas(String socioId, Double latitud, Double longitud, String buscar,
                                     boolean conServicio) {
        String consulta = normalizar(buscar);
        if (consulta.length() > MAXIMO_BUSQUEDA) {
            throw new DatosInvalidosException("buscar", "Escribe una búsqueda más corta.");
        }
        ClinicasCercanas todas = ordenadas(socioId, latitud, longitud);
        if (consulta.isEmpty() && !conServicio) {
            return todas;
        }
        List<ClinicaCercana> lista = todas.clinicas().stream()
                .filter(cercana -> !conServicio || cercana.abiertaAhora())
                .filter(cercana -> consulta.isEmpty() || coincide(cercana.clinica(), consulta))
                .toList();
        String mensaje = todas.clinicas().isEmpty() ? SIN_CLINICAS
                : !lista.isEmpty() ? todas.mensaje()
                : consulta.isEmpty() ? SIN_SERVICIO_AHORA
                : SIN_COINCIDENCIAS;
        return new ClinicasCercanas(todas.origen(), mensaje, lista);
    }

    private ClinicasCercanas ordenadas(String socioId, Double latitud, Double longitud) {
        Optional<Coordenadas> gps = coordenadas(latitud, longitud);
        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<Clinica> disponibles = clinicas.disponibles();

        if (gps.isPresent()) {
            List<ClinicaCercana> lista = porDistancia(disponibles, gps.get(), ahora);
            String mensaje = lista.isEmpty() ? SIN_CLINICAS
                    : "Clínicas afiliadas, de la más cercana a la más lejana de tu ubicación.";
            return new ClinicasCercanas(OrigenBusqueda.UBICACION, mensaje, lista);
        }

        Optional<UbicacionSede> sede = sedeConPunto(socioId);
        if (sede.isPresent()) {
            Coordenadas origen = new Coordenadas(sede.get().latitud(), sede.get().longitud());
            List<ClinicaCercana> lista = porDistancia(disponibles, origen, ahora);
            String mensaje = lista.isEmpty() ? SIN_CLINICAS
                    : "Clínicas afiliadas, de la más cercana a la más lejana de tu sede " + sede.get().nombre()
                    + ". Activa tu ubicación para ver las más cercanas a ti.";
            return new ClinicasCercanas(OrigenBusqueda.SEDE, mensaje, lista);
        }

        List<ClinicaCercana> lista = disponibles.stream()
                .sorted(Comparator.comparing(Clinica::getNombre, ORDEN_ALFABETICO))
                .map(clinica -> new ClinicaCercana(clinica, null, Horario.abierta(clinica.getHorario(), ahora)))
                .toList();
        String mensaje = lista.isEmpty() ? SIN_CLINICAS
                : "Clínicas afiliadas al gimnasio. Activa tu ubicación para ver las más cercanas a ti.";
        return new ClinicasCercanas(OrigenBusqueda.SIN_UBICACION, mensaje, lista);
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
     * Cómo llegar desde la ubicación del socio (o desde su sede si no la comparte): por cada modo, la ruta, el tiempo
     * y las indicaciones; el modo que el servicio de rutas no calcula queda con el enlace a Google Maps.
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
            Optional<Ruta> ruta = rutas.calcular(modo, desde, hasta);  // OSRM no calcula transporte público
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

    /** De la más cercana a la más lejana; las que no tienen punto en el mapa (sin distancia), al final por nombre. */
    private static boolean coincide(Clinica clinica, String consulta) {
        return normalizar(String.join(" ", texto(clinica.getNombre()), texto(clinica.getDistrito()),
                texto(clinica.getDireccion()))).contains(consulta);
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }

    /** Sin tildes, en minúsculas y con un solo espacio entre palabras: "Jesús  María" y "jesus maria" coinciden. */
    static String normalizar(String valor) {
        if (valor == null) {
            return "";
        }
        String sinTildes = Normalizer.normalize(valor, Normalizer.Form.NFKD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT).strip().replaceAll("\\s+", " ");
    }

    private static List<ClinicaCercana> porDistancia(List<Clinica> disponibles, Coordenadas origen,
                                                     LocalDateTime ahora) {
        return disponibles.stream()
                .map(clinica -> new ClinicaCercana(clinica,
                        clinica.coordenadas().map(origen::distanciaKm).orElse(null),
                        Horario.abierta(clinica.getHorario(), ahora)))
                .sorted(Comparator.comparing(ClinicaCercana::distanciaKm,
                                Comparator.nullsLast(Comparator.<Double>naturalOrder()))
                        .thenComparing(cercana -> cercana.clinica().getNombre(), ORDEN_ALFABETICO))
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
