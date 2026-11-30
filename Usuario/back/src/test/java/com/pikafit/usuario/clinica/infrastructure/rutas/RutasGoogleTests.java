package com.pikafit.usuario.clinica.infrastructure.rutas;

import static org.assertj.core.api.Assertions.assertThat;

import com.pikafit.usuario.clinica.domain.model.Coordenadas;
import com.pikafit.usuario.clinica.domain.model.Indicacion;
import com.pikafit.usuario.clinica.domain.model.ModoViaje;
import com.pikafit.usuario.clinica.domain.model.Ruta;
import com.pikafit.usuario.clinica.domain.service.Indicaciones;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Consulta a la Routes API de Google: lo que se envía, la lectura de la respuesta y las fallas. */
class RutasGoogleTests {

    private static final String EN_AUTO = """
            {"routes":[{"distanceMeters":2412,"duration":"523s",
             "polyline":{"geoJsonLinestring":{"type":"LineString",
               "coordinates":[[-77.0297,-12.1211],[-77.0301,-12.1225],[-77.031,-12.123]]}},
             "legs":[{"steps":[
              {"distanceMeters":1600,"travelMode":"DRIVE",
               "navigationInstruction":{"maneuver":"DEPART","instructions":"Dirígete al sur por Av. Arequipa"}},
              {"distanceMeters":650,"travelMode":"DRIVE",
               "navigationInstruction":{"maneuver":"TURN_RIGHT","instructions":"Gira a la derecha hacia Av. José Pardo"}},
              {"distanceMeters":162,"travelMode":"DRIVE",
               "navigationInstruction":{"maneuver":"ROUNDABOUT_RIGHT","instructions":"En la rotonda, toma la 2.ª salida"}}
             ]}]}]}
            """;

    private static final String EN_BUS = """
            {"routes":[{"distanceMeters":5300,"duration":"1680s",
             "polyline":{"geoJsonLinestring":{"type":"LineString","coordinates":[[-77.03,-12.12],[-77.0,-12.1]]}},
             "legs":[{"steps":[
              {"distanceMeters":300,"travelMode":"WALK",
               "navigationInstruction":{"maneuver":"DEPART","instructions":"Camina hacia Estación Ricardo Palma"}},
              {"distanceMeters":4800,"travelMode":"TRANSIT",
               "navigationInstruction":{"instructions":"Autobús hacia Chorrillos"},
               "transitDetails":{"stopDetails":{"departureStop":{"name":"Estación Ricardo Palma"},
                 "arrivalStop":{"name":"Estación Javier Prado"}},"headsign":"Chorrillos","stopCount":3,
                 "transitLine":{"name":"Metropolitano","nameShort":"C","vehicle":{"name":{"text":"Autobús"},"type":"BUS"}}}},
              {"distanceMeters":200,"travelMode":"WALK",
               "navigationInstruction":{"maneuver":"DESTINATION","instructions":"El destino está a la izquierda"}}
             ]}]}]}
            """;

    private HttpServer servidor;
    private final List<String> cuerpos = new ArrayList<>();
    private final List<String> llaves = new ArrayList<>();
    private String respuesta = EN_AUTO;
    private int estado = 200;

    @BeforeEach
    void levantar() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/directions/v2:computeRoutes", intercambio -> {
            cuerpos.add(new String(intercambio.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            llaves.add(intercambio.getRequestHeaders().getFirst("X-Goog-Api-Key"));
            byte[] cuerpo = (estado == 200 ? respuesta
                    : "{\"error\":{\"code\":403,\"message\":\"Routes API has not been used\"}}")
                    .getBytes(StandardCharsets.UTF_8);
            intercambio.getResponseHeaders().add("Content-Type", "application/json");
            intercambio.sendResponseHeaders(estado, cuerpo.length);
            intercambio.getResponseBody().write(cuerpo);
            intercambio.close();
        });
        servidor.start();
    }

    @AfterEach
    void apagar() {
        servidor.stop(0);
    }

    private RutasGoogle rutas() {
        String url = "http://127.0.0.1:" + servidor.getAddress().getPort();
        return new RutasGoogle(new PropiedadesRutas(true, null, Duration.ofSeconds(3), Duration.ofMinutes(10),
                "llave-de-prueba", url), Clock.systemUTC());
    }

    private static final Coordenadas ORIGEN = new Coordenadas(-12.1211, -77.0297);
    private static final Coordenadas DESTINO = new Coordenadas(-12.123, -77.031);

    @Test
    void enAutoLeeLaRutaConTraficoYSusIndicacionesEnEspanol() {
        Optional<Ruta> ruta = rutas().calcular(ModoViaje.AUTO, ORIGEN, DESTINO);
        assertThat(ruta).isPresent();
        assertThat(ruta.get().distanciaMetros()).isEqualTo(2412);
        assertThat(ruta.get().duracionSegundos()).isEqualTo(523);
        assertThat(ruta.get().trazo()).hasSize(3).first().isEqualTo(new Coordenadas(-12.1211, -77.0297));
        assertThat(cuerpos).singleElement().asString()
                .contains("\"travelMode\":\"DRIVE\"").contains("\"routingPreference\":\"TRAFFIC_AWARE\"")
                .contains("\"polylineEncoding\":\"GEO_JSON_LINESTRING\"").contains("\"languageCode\":\"es-419\"");
        assertThat(llaves).containsExactly("llave-de-prueba");

        List<Indicacion> pasos = Indicaciones.de(ruta.get().maniobras(), ModoViaje.AUTO, "Desde tu ubicación",
                "Clínica Surco");
        assertThat(pasos).extracting(Indicacion::texto).containsExactly(
                "Dirígete al sur por Av. Arequipa.",
                "Gira a la derecha hacia Av. José Pardo.",
                "En la rotonda, toma la 2.ª salida.",
                "Llegas a Clínica Surco.");
        assertThat(pasos).extracting(Indicacion::icono).containsExactly("salida", "derecha", "ovalo", "llegada");
        assertThat(pasos).extracting(Indicacion::distanciaTexto).containsExactly("1.6 km", "650 m", "160 m", null);
    }

    @Test
    void enTransportePublicoDiceQueLineaTomarDondeSubirYDondeBajar() {
        respuesta = EN_BUS;
        Optional<Ruta> ruta = rutas().calcular(ModoViaje.TRANSPORTE, ORIGEN, DESTINO);
        assertThat(ruta).isPresent();
        assertThat(ruta.get().duracionSegundos()).isEqualTo(1680);
        assertThat(cuerpos).singleElement().asString().contains("\"travelMode\":\"TRANSIT\"")
                .doesNotContain("routingPreference");

        List<Indicacion> pasos = Indicaciones.de(ruta.get().maniobras(), ModoViaje.TRANSPORTE, "Desde tu ubicación",
                "Clínica Surco");
        assertThat(pasos).extracting(Indicacion::texto).containsExactly(
                "Camina hacia Estación Ricardo Palma.",
                "Toma el autobús C en Estación Ricardo Palma hacia Chorrillos y baja en Estación Javier Prado"
                        + " (3 paradas).",
                "Llegas a Clínica Surco.");
        assertThat(pasos).extracting(Indicacion::icono).containsExactly("salida", "bus", "llegada");
    }

    @Test
    void aPieNoPideTrafico() {
        rutas().calcular(ModoViaje.PIE, ORIGEN, DESTINO);
        assertThat(cuerpos).singleElement().asString().contains("\"travelMode\":\"WALK\"")
                .doesNotContain("routingPreference");
    }

    @Test
    void sinRutaOConLaLlaveRechazadaNoHayRuta() {
        respuesta = "{}";
        assertThat(rutas().calcular(ModoViaje.TRANSPORTE, ORIGEN, DESTINO)).isEmpty();
        estado = 403;
        assertThat(rutas().calcular(ModoViaje.AUTO, ORIGEN, DESTINO)).isEmpty();
    }

    @Test
    void unaRutaYaCalculadaNoSeConsultaDeNuevoCercaDelMismoPunto() {
        RutasGoogle rutas = rutas();
        rutas.calcular(ModoViaje.AUTO, new Coordenadas(-12.12110, -77.02970), DESTINO);
        rutas.calcular(ModoViaje.AUTO, new Coordenadas(-12.12112, -77.02968), DESTINO);
        assertThat(cuerpos).hasSize(1);
    }
}
