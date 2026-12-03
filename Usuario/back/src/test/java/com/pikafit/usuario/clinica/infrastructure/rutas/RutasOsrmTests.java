package com.pikafit.usuario.clinica.infrastructure.rutas;

import static org.assertj.core.api.Assertions.assertThat;

import com.pikafit.usuario.clinica.domain.model.Coordenadas;
import com.pikafit.usuario.clinica.domain.model.Maniobra;
import com.pikafit.usuario.clinica.domain.model.ModoViaje;
import com.pikafit.usuario.clinica.domain.model.Ruta;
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

/** Lectura de la respuesta de OSRM, la caché por punto de partida y las fallas del servidor. */
class RutasOsrmTests {

    private static final String RESPUESTA = """
            {"code":"Ok","routes":[{"distance":2412.3,"duration":468.9,"weight":468.9,"weight_name":"routability",
             "geometry":{"type":"LineString","coordinates":[[-77.0297,-12.1211],[-77.0301,-12.1225],[-77.031,-12.123]]},
             "legs":[{"distance":2412.3,"duration":468.9,"summary":"Avenida Arequipa","steps":[
              {"distance":1600.2,"duration":300,"name":"Avenida Arequipa","ref":"","mode":"driving",
               "maneuver":{"type":"depart","bearing_before":0,"bearing_after":182,"location":[-77.0297,-12.1211]}},
              {"distance":650,"duration":120,"name":"","ref":"PE-1S","mode":"driving",
               "maneuver":{"type":"roundabout","modifier":"right","exit":2,"bearing_after":270}},
              {"distance":0,"duration":0,"name":"Avenida José Pardo","mode":"driving",
               "maneuver":{"type":"arrive","modifier":"left","bearing_after":0}}]}]}],
             "waypoints":[{"name":"Avenida Arequipa","location":[-77.0297,-12.1211]}]}
            """;

    private HttpServer servidor;
    private final List<String> pedidas = new ArrayList<>();
    private int estado = 200;

    @BeforeEach
    void levantar() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/", intercambio -> {
            pedidas.add(intercambio.getRequestURI().toString());
            byte[] cuerpo = (estado == 200 ? RESPUESTA : "{\"code\":\"NoRoute\"}").getBytes(StandardCharsets.UTF_8);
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

    private RutasOsrm rutas(boolean habilitado) {
        String url = "http://127.0.0.1:" + servidor.getAddress().getPort();
        return new RutasOsrm(new PropiedadesRutas(habilitado, url, Duration.ofSeconds(3), Duration.ofMinutes(10),
                null, null),
                Clock.systemUTC());
    }

    @Test
    void leeLaRutaConSuTrazoYSusManiobras() {
        Optional<Ruta> ruta = rutas(true).calcular(ModoViaje.AUTO, new Coordenadas(-12.12113, -77.02971),
                new Coordenadas(-12.123, -77.031));
        assertThat(ruta).isPresent();
        assertThat(ruta.get().distanciaMetros()).isEqualTo(2412.3);
        assertThat(ruta.get().duracionSegundos()).isEqualTo(468.9);
        assertThat(ruta.get().trazo()).first().isEqualTo(new Coordenadas(-12.1211, -77.0297));
        assertThat(ruta.get().trazo()).hasSize(3);
        assertThat(ruta.get().maniobras()).containsExactly(
                new Maniobra("depart", null, "Avenida Arequipa", 1600.2, null, 182),
                new Maniobra("roundabout", "right", "PE-1S", 650, 2, 270),
                new Maniobra("arrive", "left", "Avenida José Pardo", 0, null, 0));
        assertThat(pedidas).singleElement().asString()
                .startsWith("/routed-car/route/v1/driving/-77.029700,-12.121100;-77.031000,-12.123000?")
                .contains("geometries=geojson").contains("steps=true");
    }

    @Test
    void aPieUsaElPerfilPeatonalYElTransporteNoSeCalcula() {
        RutasOsrm rutas = rutas(true);
        Coordenadas destino = new Coordenadas(-12.123, -77.031);
        assertThat(rutas.calcular(ModoViaje.PIE, new Coordenadas(-12.1211, -77.0297), destino)).isPresent();
        assertThat(rutas.calcular(ModoViaje.TRANSPORTE, new Coordenadas(-12.1211, -77.0297), destino)).isEmpty();
        assertThat(pedidas).singleElement().asString().startsWith("/routed-foot/");
    }

    @Test
    void unaRutaYaCalculadaNoSeConsultaDeNuevoCercaDelMismoPunto() {
        RutasOsrm rutas = rutas(true);
        Coordenadas destino = new Coordenadas(-12.123, -77.031);
        rutas.calcular(ModoViaje.AUTO, new Coordenadas(-12.12110, -77.02970), destino);
        rutas.calcular(ModoViaje.AUTO, new Coordenadas(-12.12112, -77.02968), destino);  // a 3 m
        assertThat(pedidas).hasSize(1);
        rutas.calcular(ModoViaje.AUTO, new Coordenadas(-12.1300, -77.0300), destino);   // a 1 km
        assertThat(pedidas).hasSize(2);
    }

    @Test
    void siElServidorFallaOEstaDeshabilitadoNoHayRuta() {
        estado = 503;
        Coordenadas origen = new Coordenadas(-12.1211, -77.0297);
        Coordenadas destino = new Coordenadas(-12.123, -77.031);
        assertThat(rutas(true).calcular(ModoViaje.AUTO, origen, destino)).isEmpty();
        pedidas.clear();
        assertThat(rutas(false).calcular(ModoViaje.AUTO, origen, destino)).isEmpty();
        assertThat(pedidas).isEmpty();
    }
}
