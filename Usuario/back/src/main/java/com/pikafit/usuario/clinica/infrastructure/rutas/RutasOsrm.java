package com.pikafit.usuario.clinica.infrastructure.rutas;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.pikafit.usuario.clinica.application.port.ProveedorRutas;
import com.pikafit.usuario.clinica.domain.model.Coordenadas;
import com.pikafit.usuario.clinica.domain.model.Maniobra;
import com.pikafit.usuario.clinica.domain.model.ModoViaje;
import com.pikafit.usuario.clinica.domain.model.Ruta;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Rutas con OSRM (https://project-osrm.org): en auto con el perfil routed-car y a pie con routed-foot. Cada ruta se
 * guarda unos minutos en memoria para el mismo punto de partida (redondeado a unos 10 m), así no se consulta de
 * nuevo cada vez que el socio abre la clínica o el GPS se mueve un poco. Si el servicio falla, la ruta queda como
 * no disponible y "Cómo llegar" ofrece Google Maps.
 * Reglas del servidor público (routing.openstreetmap.de/about.html): identificarse con un User-Agent válido y como
 * máximo una consulta por segundo; por eso las consultas salen de una en una y con un segundo entre ellas.
 */
class RutasOsrm implements ProveedorRutas {

    private static final Logger REGISTRO = LoggerFactory.getLogger(RutasOsrm.class);
    private static final int MAXIMO_EN_CACHE = 500;
    private static final Duration ENTRE_CONSULTAS = Duration.ofMillis(1100);
    private static final Map<ModoViaje, String> PERFILES = Map.of(
            ModoViaje.AUTO, "routed-car", ModoViaje.PIE, "routed-foot");

    private final PropiedadesRutas propiedades;
    private final RestClient cliente;
    private final Clock reloj;
    private final Map<String, Guardada> cache = new ConcurrentHashMap<>();
    private final Object turno = new Object();
    private long ultimaConsulta;  // System.nanoTime() de la última consulta al servidor

    RutasOsrm(PropiedadesRutas propiedades, Clock reloj) {
        this.propiedades = propiedades;
        this.reloj = reloj;
        // HTTP/1.1: el más simple y el que acepta cualquier servidor OSRM
        HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(propiedades.tiempoEspera())
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
        fabrica.setReadTimeout(propiedades.tiempoEspera());
        this.cliente = RestClient.builder()
                .baseUrl(propiedades.urlBase())
                .requestFactory(fabrica)
                // Política de uso del servidor público: identificar la aplicación
                .defaultHeader("User-Agent", "PikaFit/1.0 (gimnasio; rutas a clinicas afiliadas)")
                .build();
    }

    @Override
    public Optional<Ruta> calcular(ModoViaje modo, Coordenadas origen, Coordenadas destino) {
        String perfil = PERFILES.get(modo);
        if (perfil == null) {
            return Optional.empty();  // el transporte público no lo calcula OSRM
        }
        if (!propiedades.habilitado()) {
            return Optional.empty();
        }
        Coordenadas desde = redondear(origen, 4);
        Coordenadas hasta = redondear(destino, 5);
        String clave = modo + "|" + punto(desde) + "|" + punto(hasta);
        Instant ahora = Instant.now(reloj);
        Guardada guardada = cache.get(clave);
        if (guardada != null && guardada.vence().isAfter(ahora)) {
            REGISTRO.info("Ruta ({}) tomada de la caché", perfil);
            return Optional.of(guardada.ruta());
        }
        Optional<Ruta> ruta = consultar(perfil, desde, hasta);
        ruta.ifPresent(calculada -> guardar(clave, calculada, ahora));
        return ruta;
    }

    private Optional<Ruta> consultar(String perfil, Coordenadas desde, Coordenadas hasta) {
        synchronized (turno) {  // una consulta a la vez y al menos un segundo entre ellas
            esperarTurno();
            try {
                return pedir(perfil, desde, hasta);
            } finally {
                ultimaConsulta = System.nanoTime();
            }
        }
    }

    private void esperarTurno() {
        long faltan = ENTRE_CONSULTAS.toNanos() - (System.nanoTime() - ultimaConsulta);
        if (ultimaConsulta != 0 && faltan > 0) {
            try {
                Thread.sleep(Duration.ofNanos(faltan));
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private Optional<Ruta> pedir(String perfil, Coordenadas desde, Coordenadas hasta) {
        try {
            Respuesta respuesta = cliente.get()
                    // Sin variables de plantilla: OSRM espera la "," y el ";" tal cual, sin codificar
                    .uri("/" + perfil + "/route/v1/driving/" + punto(desde) + ";" + punto(hasta)
                            + "?overview=full&geometries=geojson&steps=true")
                    .retrieve()
                    .body(Respuesta.class);
            if (respuesta == null || !"Ok".equals(respuesta.code()) || respuesta.routes() == null
                    || respuesta.routes().isEmpty()) {
                REGISTRO.warn("El servicio de rutas no encontró una ruta ({}): {}", perfil,
                        respuesta == null ? "respuesta vacía" : respuesta.code());
                return Optional.empty();
            }
            Ruta ruta = ruta(respuesta.routes().getFirst());
            REGISTRO.info("Ruta calculada ({}): {} m con {} indicaciones", perfil, Math.round(ruta.distanciaMetros()),
                    ruta.maniobras().size());
            return Optional.of(ruta);
        } catch (RuntimeException error) {
            // El tipo y el mensaje dicen si fue la red (sin internet, tiempo agotado) o el servidor (429, 503…)
            REGISTRO.warn("No se pudo calcular la ruta ({}) con {}: {} {}", perfil, propiedades.urlBase(),
                    error.getClass().getSimpleName(), error.getMessage());
            return Optional.empty();
        }
    }

    private static Ruta ruta(RutaOsrm ruta) {
        List<Coordenadas> trazo = ruta.geometry() == null || ruta.geometry().coordinates() == null ? List.of()
                : ruta.geometry().coordinates().stream()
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
                    Giro giro = paso.maneuver() == null ? new Giro(null, null, null, null) : paso.maneuver();
                    String via = paso.name() == null || paso.name().isBlank() ? paso.ref() : paso.name();
                    maniobras.add(new Maniobra(giro.type(), giro.modifier(), via, paso.distance(), giro.exit(),
                            giro.bearingAfter()));
                }
            }
        }
        return new Ruta(ruta.distance(), ruta.duration(), trazo, maniobras);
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

    /** OSRM recibe "longitud,latitud". */
    private static String punto(Coordenadas punto) {
        return String.format(Locale.ROOT, "%.6f,%.6f", punto.longitud(), punto.latitud());
    }

    private record Guardada(Ruta ruta, Instant vence) {
    }

    // Respuesta de OSRM (solo lo que se usa)
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Respuesta(String code, List<RutaOsrm> routes) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record RutaOsrm(double distance, double duration, Geometria geometry, List<Tramo> legs) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Geometria(List<List<Double>> coordinates) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Tramo(List<Paso> steps) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Paso(double distance, String name, String ref, Giro maneuver) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Giro(String type, String modifier, Integer exit, @JsonProperty("bearing_after") Integer bearingAfter) {
    }
}
