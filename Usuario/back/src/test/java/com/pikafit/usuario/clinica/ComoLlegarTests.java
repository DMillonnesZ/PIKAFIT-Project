package com.pikafit.usuario.clinica;

import static org.assertj.core.api.Assertions.assertThat;

import com.pikafit.usuario.PruebaIntegracion;
import com.pikafit.usuario.clinica.application.service.ClinicaService;
import com.pikafit.usuario.clinica.domain.model.Coordenadas;
import java.util.List;
import java.util.Map;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** "Cómo llegar": rutas en auto y a pie desde el GPS o la sede, y transporte público en Google Maps. */
class ComoLlegarTests extends PruebaIntegracion {

    private static final String CORREO = "lucia.ramos@gmail.com";
    private static final String KENNEDY = "?latitud=-12.1211&longitud=-77.0297";

    private ObjectId sedeId;
    private Document miraflores;
    private String acceso;

    @BeforeEach
    void preparar() throws Exception {
        sedeId = sede("PikaFit Surco", -12.1450, -76.9950);
        acceso = sesionActiva(socio("Lucía", "Ramos", CORREO, sedeId), CORREO);
        miraflores = clinica("Clínica Miraflores", -12.1230, -77.0310);
    }

    private String ruta() {
        return "/api/v1/clinicas/clinica-miraflores-" + miraflores.getString("codigo") + "/ruta";
    }

    @Test
    void desdeLaUbicacionTraeAutoTransporteYPie() throws Exception {
        MvcResult respuesta = get(ruta() + KENNEDY, acceso);
        assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
        assertThat((String) leer(respuesta, "$.origen")).isEqualTo("ubicacion");
        assertThat((String) leer(respuesta, "$.desde.nombre")).isEqualTo("Tu ubicación");
        assertThat((String) leer(respuesta, "$.hasta.nombre")).isEqualTo("Clínica Miraflores");
        assertThat((String) leer(respuesta, "$.hasta.direccion")).isEqualTo("Av. Larco 123, Miraflores");
        assertThat((List<String>) leer(respuesta, "$.opciones[*].modo")).containsExactly("auto", "transporte", "pie");
        assertThat((List<String>) leer(respuesta, "$.opciones[*].nombre"))
                .containsExactly("En auto", "Transporte público", "A pie");

        Map<String, Object> auto = leer(respuesta, "$.opciones[0]");
        assertThat(auto).containsEntry("disponible", true).containsEntry("duracion_texto", "8 min")
                .containsEntry("distancia_texto", "2.4 km").doesNotContainKey("mensaje");
        assertThat((List<String>) leer(respuesta, "$.opciones[0].indicaciones[*].texto")).containsExactly(
                "Desde tu ubicación, toma Avenida Arequipa en dirección sur.",
                "Gira a la derecha en Avenida José Pardo.",
                "Llegas a Clínica Miraflores, a tu izquierda.");
        assertThat((List<String>) leer(respuesta, "$.opciones[0].indicaciones[*].distancia_texto"))
                .containsExactly("1.6 km", "800 m");  // José Pardo: 650 m + 150 m del tramo que sigue recto
        assertThat((List<String>) leer(respuesta, "$.opciones[0].indicaciones[*].icono"))
                .containsExactly("salida", "derecha", "llegada");
        assertThat((List<List<Double>>) leer(respuesta, "$.opciones[0].trazo"))
                .containsExactly(List.of(-12.1211, -77.0297), List.of(-12.123, -77.031));
        assertThat((String) leer(respuesta, "$.opciones[0].mapa_url")).isEqualTo(
                "https://www.google.com/maps/dir/?api=1&origin=-12.1211,-77.0297&destination=-12.123,-77.031"
                + "&travelmode=driving");

        assertThat((Map<String, Object>) leer(respuesta, "$.opciones[1]")).containsEntry("disponible", false)
                .containsKey("mensaje").doesNotContainKey("duracion_texto");
        assertThat((String) leer(respuesta, "$.opciones[1].mapa_url")).endsWith("&travelmode=transit");

        assertThat((String) leer(respuesta, "$.opciones[2].duracion_texto")).isEqualTo("28 min");
        assertThat((String) leer(respuesta, "$.opciones[2].indicaciones[0].texto"))
                .isEqualTo("Desde tu ubicación, camina por Avenida Arequipa en dirección sur.");
        assertThat(rutas.origenes()).containsOnly(new Coordenadas(-12.1211, -77.0297));
    }

    @Test
    void sinUbicacionSaleDeLaSede() throws Exception {
        MvcResult respuesta = get(ruta(), acceso);
        assertThat(estado(respuesta)).isEqualTo(200);
        assertThat((String) leer(respuesta, "$.origen")).isEqualTo("sede");
        assertThat((String) leer(respuesta, "$.desde.nombre")).isEqualTo("PikaFit Surco");
        assertThat((String) leer(respuesta, "$.mensaje")).contains("PikaFit Surco").contains("Activa tu ubicación");
        assertThat((String) leer(respuesta, "$.opciones[0].indicaciones[0].texto")).startsWith("Desde tu sede,");
        assertThat(rutas.origenes()).containsOnly(new Coordenadas(-12.1450, -76.9950));
    }

    @Test
    void siElServicioDeRutasFallaQuedaGoogleMaps() throws Exception {
        rutas.caer();
        MvcResult respuesta = get(ruta() + KENNEDY, acceso);
        assertThat(estado(respuesta)).isEqualTo(200);
        assertThat((List<Boolean>) leer(respuesta, "$.opciones[*].disponible")).containsOnly(false);
        assertThat((String) leer(respuesta, "$.opciones[0].mensaje")).contains("Google Maps");
        assertThat((String) leer(respuesta, "$.opciones[2].mapa_url")).endsWith("&travelmode=walking");
    }

    @Test
    void sinUbicacionNiPuntoDeSedePideActivarLaUbicacion() throws Exception {
        cambiar("sedes", sedeId, new Document("latitud", null).append("longitud", null));
        MvcResult respuesta = get(ruta(), acceso);
        assertThat(estado(respuesta)).isEqualTo(409);
        assertThat((String) leer(respuesta, "$.message")).isEqualTo(ClinicaService.SIN_ORIGEN);
    }

    @Test
    void unaClinicaSinPuntoEnElMapaNoTieneRuta() throws Exception {
        cambiarClinica(miraflores, "latitud", null);
        MvcResult respuesta = get(ruta() + KENNEDY, acceso);
        assertThat(estado(respuesta)).isEqualTo(409);
        assertThat((String) leer(respuesta, "$.message")).isEqualTo(ClinicaService.SIN_PUNTO);
    }

    @Test
    void validaLaUbicacionYLaClinica() throws Exception {
        assertThat(estado(get(ruta() + "?latitud=-12.12", acceso))).isEqualTo(400);
        assertThat(estado(get("/api/v1/clinicas/no-existe/ruta" + KENNEDY, acceso))).isEqualTo(404);
        assertThat(estado(get(ruta() + KENNEDY, "token-falso"))).isEqualTo(401);
    }
}
