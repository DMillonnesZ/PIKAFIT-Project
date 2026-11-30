package com.pikafit.usuario.clinica.infrastructure.rutas;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.pikafit.usuario.clinica.application.port.ProveedorRutas;
import com.pikafit.usuario.clinica.domain.model.Coordenadas;
import com.pikafit.usuario.clinica.domain.model.Maniobra;
import com.pikafit.usuario.clinica.domain.model.ModoViaje;
import com.pikafit.usuario.clinica.domain.model.Ruta;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Rutas con la Routes API de Google (computeRoutes): en auto con el tráfico del momento, en transporte público (buses,
 * Metropolitano, metro) y a pie. Las indicaciones llegan redactadas en español; en transporte público se arman con la
 * línea, el paradero de subida y el de bajada. Cada ruta se reutiliza un momento para el mismo punto de partida.
 * Llave: Google Cloud, API "Routes API" activada (GOOGLE_RUTAS_LLAVE).
 */
class RutasGoogle implements ProveedorRutas {

    private static final Logger REGISTRO = LoggerFactory.getLogger(RutasGoogle.class);
    private static final int MAXIMO_EN_CACHE = 500;
    private static final Locale ES = Locale.of("es");
    /** Solo los campos que se usan: Google cobra y responde según lo que se pide. */
    private static final String CAMPOS = String.join(",",
            "routes.distanceMeters",
            "routes.duration",
            "routes.polyline.geoJsonLinestring",
            "routes.legs.steps.distanceMeters",
            "routes.legs.steps.navigationInstruction",
            "routes.legs.steps.travelMode",
            "routes.legs.steps.transitDetails");
    private static final Map<ModoViaje, String> MODOS = Map.of(
            ModoViaje.AUTO, "DRIVE", ModoViaje.TRANSPORTE, "TRANSIT", ModoViaje.PIE, "WALK");

    private final PropiedadesRutas propiedades;
    private final RestClient cliente;
    private final Clock reloj;
    private final Map<String, Guardada> cache = new ConcurrentHashMap<>();

    RutasGoogle(PropiedadesRutas propiedades, Clock reloj) {
        this.propiedades = propiedades;
        this.reloj = reloj;
        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(propiedades.tiempoEspera())
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
        fabrica.setReadTimeout(propiedades.tiempoEspera());
        this.cliente = RestClient.builder()
                .baseUrl(propiedades.googleUrl())
                .requestFactory(fabrica)
                .defaultHeader("X-Goog-Api-Key", propiedades.googleLlave())
                .defaultHeader("X-Goog-FieldMask", CAMPOS)
                .build();
    }

    @Override
    public Optional<Ruta> calcular(ModoViaje modo, Coordenadas origen, Coordenadas destino) {
        if (!propiedades.habilitado()) {
            return Optional.empty();
        }
        Coordenadas desde = redondear(origen, 4);
        Coordenadas hasta = redondear(destino, 5);
        String clave = modo + "|" + desde + "|" + hasta;
        Instant ahora = Instant.now(reloj);
        Guardada guardada = cache.get(clave);
        if (guardada != null && guardada.vence().isAfter(ahora)) {
            REGISTRO.info("Ruta ({}) tomada de la caché", MODOS.get(modo));
            return Optional.of(guardada.ruta());
        }
        Optional<Ruta> ruta = pedir(modo, desde, hasta);
        ruta.ifPresent(calculada -> guardar(clave, calculada, ahora));
        return ruta;
    }

    private Optional<Ruta> pedir(ModoViaje modo, Coordenadas desde, Coordenadas hasta) {
        String modoGoogle = MODOS.get(modo);
        try {
            Respuesta respuesta = cliente.post()
                    .uri("/directions/v2:computeRoutes")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(cuerpo(modoGoogle, desde, hasta))
                    .retrieve()
                    .body(Respuesta.class);
            if (respuesta == null || respuesta.routes() == null || respuesta.routes().isEmpty()) {
                // Pasa en transporte público cuando ninguna línea conecta los dos puntos
                REGISTRO.info("Google no encontró una ruta ({})", modoGoogle);
                return Optional.empty();
            }
            Ruta ruta = ruta(respuesta.routes().getFirst());
            REGISTRO.info("Ruta calculada con Google ({}): {} m en {} s con {} indicaciones", modoGoogle,
                    Math.round(ruta.distanciaMetros()), Math.round(ruta.duracionSegundos()), ruta.maniobras().size());
            return Optional.of(ruta);
        } catch (RestClientResponseException error) {
            // 400: datos de la consulta · 403: llave inválida o Routes API sin activar · 429: cuota agotada
            String detalle = error.getResponseBodyAsString();
            REGISTRO.warn("Google rechazó la ruta ({}): {} {}", modoGoogle, error.getStatusCode().value(),
                    detalle.length() > 400 ? detalle.substring(0, 400) : detalle);
            return Optional.empty();
        } catch (RuntimeException error) {
            REGISTRO.warn("No se pudo calcular la ruta ({}) con Google: {} {}", modoGoogle,
                    error.getClass().getSimpleName(), error.getMessage());
            return Optional.empty();
        }
    }

    private static Map<String, Object> cuerpo(String modo, Coordenadas desde, Coordenadas hasta) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("origin", punto(desde));
        cuerpo.put("destination", punto(hasta));
        cuerpo.put("travelMode", modo);
        if ("DRIVE".equals(modo)) {
            cuerpo.put("routingPreference", "TRAFFIC_AWARE");  // solo en auto: en los otros modos Google lo rechaza
        }
        cuerpo.put("polylineEncoding", "GEO_JSON_LINESTRING");
        cuerpo.put("languageCode", "es-419");
        cuerpo.put("regionCode", "PE");
        cuerpo.put("units", "METRIC");
        return cuerpo;
    }

    private static Map<String, Object> punto(Coordenadas punto) {
        return Map.of("location", Map.of("latLng", Map.of("latitude", punto.latitud(), "longitude", punto.longitud())));
    }

    static Ruta ruta(RutaGoogle ruta) {
        List<Coordenadas> trazo = ruta.polyline() == null || ruta.polyline().geoJsonLinestring() == null
                || ruta.polyline().geoJsonLinestring().coordinates() == null ? List.of()
                : ruta.polyline().geoJsonLinestring().coordinates().stream()
                        .filter(par -> par != null && par.size() >= 2)
                        .map(par -> new Coordenadas(par.get(1), par.get(0)))  // GeoJSON: [longitud, latitud]
                        .toList();
        List<Maniobra> maniobras = new ArrayList<>();
        if (ruta.legs() != null) {
            for (Tramo tramo : ruta.legs()) {
                if (tramo.steps() == null) {
                    continue;
                }
                for (Paso paso : tramo.steps()) {
                    maniobra(paso).ifPresent(maniobras::add);
                }
            }
        }
        maniobras.add(new Maniobra("arrive", null, null, 0, null, null));  // "Llegas a Clínica …"
        double distancia = ruta.distanceMeters() == null ? 0 : ruta.distanceMeters();
        return new Ruta(distancia, segundos(ruta.duration()), trazo, maniobras);
    }

    private static Optional<Maniobra> maniobra(Paso paso) {
        double metros = paso.distanceMeters() == null ? 0 : paso.distanceMeters();
        if ("TRANSIT".equals(paso.travelMode()) && paso.transitDetails() != null) {
            return Optional.of(new Maniobra("transit", null, null, metros, null, null, enTransporte(
                    paso.transitDetails())));
        }
        Instruccion instruccion = paso.navigationInstruction();
        String maniobra = instruccion == null || instruccion.maneuver() == null ? "" : instruccion.maneuver();
        if ("DESTINATION".equals(maniobra)) {
            return Optional.empty();  // la llegada la agrega la app con el nombre de la clínica
        }
        String texto = instruccion == null || instruccion.instructions() == null
                || instruccion.instructions().isBlank() ? null
                : instruccion.instructions().strip().replace('\n', ' ');
        String[] giro = giro(maniobra);
        if (texto == null && "WALK".equals(paso.travelMode()) && "depart".equals(giro[0])) {
            texto = "Camina";
        }
        return Optional.of(new Maniobra(giro[0], giro[1], null, metros, null, null, texto));
    }

    /** "Toma el bus 201 en Paradero Larco hacia Chorrillos y baja en Paradero Benavides (5 paradas)". */
    static String enTransporte(Transporte detalle) {
        Linea linea = detalle.transitLine();
        String vehiculo = linea == null || linea.vehicle() == null || linea.vehicle().name() == null
                || linea.vehicle().name().text() == null ? "transporte" : linea.vehicle().name().text().strip();
        String nombre = linea == null ? null
                : linea.nameShort() != null && !linea.nameShort().isBlank() ? linea.nameShort().strip()
                : linea.name() != null && !linea.name().isBlank() ? linea.name().strip() : null;
        StringBuilder texto = new StringBuilder("Toma el ").append(vehiculo.toLowerCase(ES));
        if (nombre != null) {
            texto.append(' ').append(nombre);
        }
        Paradas paradas = detalle.stopDetails();
        if (paradas != null && paradas.departureStop() != null && paradas.departureStop().name() != null) {
            texto.append(" en ").append(paradas.departureStop().name().strip());
        }
        if (detalle.headsign() != null && !detalle.headsign().isBlank()) {
            texto.append(" hacia ").append(detalle.headsign().strip());
        }
        if (paradas != null && paradas.arrivalStop() != null && paradas.arrivalStop().name() != null) {
            texto.append(" y baja en ").append(paradas.arrivalStop().name().strip());
        }
        if (detalle.stopCount() != null && detalle.stopCount() > 0) {
            texto.append(detalle.stopCount() == 1 ? " (1 parada)" : " (" + detalle.stopCount() + " paradas)");
        }
        return texto.toString();
    }

    /** Maniobra de Google → tipo y modificador como los de OSRM (para el icono de la indicación). */
    private static String[] giro(String maniobra) {
        return switch (maniobra) {
            case "DEPART" -> new String[] {"depart", null};
            case "TURN_LEFT" -> new String[] {"turn", "left"};
            case "TURN_RIGHT" -> new String[] {"turn", "right"};
            case "TURN_SLIGHT_LEFT", "RAMP_LEFT" -> new String[] {"turn", "slight left"};
            case "TURN_SLIGHT_RIGHT", "RAMP_RIGHT" -> new String[] {"turn", "slight right"};
            case "TURN_SHARP_LEFT" -> new String[] {"turn", "sharp left"};
            case "TURN_SHARP_RIGHT" -> new String[] {"turn", "sharp right"};
            case "UTURN_LEFT", "UTURN_RIGHT" -> new String[] {"turn", "uturn"};
            case "FORK_LEFT" -> new String[] {"fork", "slight left"};
            case "FORK_RIGHT" -> new String[] {"fork", "slight right"};
            case "ROUNDABOUT_LEFT", "ROUNDABOUT_RIGHT" -> new String[] {"roundabout", null};
            case "MERGE" -> new String[] {"merge", null};
            default -> new String[] {"continue", "straight"};  // STRAIGHT, NAME_CHANGE, FERRY, sin maniobra
        };
    }

    /** Google entrega las duraciones como "523s". */
    static double segundos(String duracion) {
        if (duracion == null || duracion.isBlank()) {
            return 0;
        }
        try {
            return Double.parseDouble(duracion.strip().replace("s", ""));
        } catch (NumberFormatException error) {
            return 0;
        }
    }

    private void guardar(String clave, Ruta ruta, Instant ahora) {
        if (cache.size() >= MAXIMO_EN_CACHE) {
            cache.values().removeIf(guardada -> !guardada.vence().isAfter(ahora));
            if (cache.size() >= MAXIMO_EN_CACHE) {
                cache.clear();
            }
        }
        cache.put(clave, new Guardada(ruta, ahora.plus(propiedades.cache())));
    }

    private static Coordenadas redondear(Coordenadas punto, int decimales) {
        double factor = Math.pow(10, decimales);
        return new Coordenadas(Math.round(punto.latitud() * factor) / factor,
                Math.round(punto.longitud() * factor) / factor);
    }

    private record Guardada(Ruta ruta, Instant vence) {
    }

    // Respuesta de computeRoutes (solo lo que se usa)
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Respuesta(List<RutaGoogle> routes) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record RutaGoogle(Integer distanceMeters, String duration, Trazo polyline, List<Tramo> legs) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Trazo(Linestring geoJsonLinestring) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Linestring(List<List<Double>> coordinates) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Tramo(List<Paso> steps) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Paso(Integer distanceMeters, Instruccion navigationInstruction, String travelMode,
                Transporte transitDetails) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Instruccion(String maneuver, String instructions) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Transporte(Paradas stopDetails, String headsign, Linea transitLine, Integer stopCount) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Paradas(Parada departureStop, Parada arrivalStop) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Parada(String name) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Linea(String name, String nameShort, Vehiculo vehicle) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Vehiculo(Texto name, String type) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Texto(String text) {
    }
}
