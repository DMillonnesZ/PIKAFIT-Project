package com.pikafit.usuario.shared.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pikafit.usuario.PruebaIntegracion;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MvcResult;

/** Rate limiting por IP en las rutas públicas de la cuenta (con un límite bajo para probarlo). */
@TestPropertySource(properties = {"app.limites.inicio-sesion=3/min", "app.limites.recuperacion=2/hour"})
class LimiteDeSolicitudesTests extends PruebaIntegracion {

    private static final String CUERPO = "{\"correo\":\"nadie@gmail.com\",\"contrasena\":\"Una-Clave-2026\"}";

    @Test
    void alPasarElLimiteResponde429ConRetryAfter() throws Exception {
        for (int i = 0; i < 3; i++) {
            assertThat(estado(post("/api/v1/auth/sesion", CUERPO))).isEqualTo(401);
        }
        MvcResult respuesta = post("/api/v1/auth/sesion", CUERPO);
        assertThat(estado(respuesta)).isEqualTo(429);
        assertThat((String) leer(respuesta, "$.codigo")).isEqualTo("DEMASIADAS_SOLICITUDES");
        assertThat(Integer.parseInt(respuesta.getResponse().getHeader("Retry-After"))).isBetween(1, 60);
    }

    @Test
    void superarElLimiteDejaUnSoloEventoPorVentana() throws Exception {
        for (int i = 0; i < 6; i++) {
            postDesde("203.0.113.77", "/api/v1/auth/sesion", CUERPO);
        }
        List<Document> eventos = mongo.getCollection("eventos_seguridad")
                .find(new Document("tipo", "limite_solicitudes")).into(new ArrayList<>());
        assertThat(eventos).hasSize(1);
        assertThat(eventos.getFirst().getString("zona")).isEqualTo("inicio_sesion");
        assertThat(eventos.getFirst().getString("ip")).isEqualTo("203.0.113.77");
        assertThat(eventos.getFirst().getString("origen")).isEqualTo("app");
    }

    @Test
    void cadaRutaTieneSuPropioLimite() throws Exception {
        String correo = "{\"correo\":\"nadie@gmail.com\"}";
        assertThat(estado(post("/api/v1/auth/recuperacion", correo))).isEqualTo(202);
        assertThat(estado(post("/api/v1/auth/recuperacion", correo))).isEqualTo(202);
        assertThat(estado(post("/api/v1/auth/recuperacion", correo))).isEqualTo(429);
    }

    @Test
    void laVentanaSeLiberaAlTerminar() {
        Instant inicio = Instant.parse("2026-11-24T10:00:00Z");
        LimitadorDeSolicitudes limitador = new LimitadorDeSolicitudes(Clock.fixed(inicio, ZoneOffset.UTC));
        LimitadorDeSolicitudes.Limite dos = LimitadorDeSolicitudes.Limite.de("2/min");
        assertThat(limitador.consumir("ip", dos)).isZero();
        assertThat(limitador.consumir("ip", dos)).isZero();
        assertThat(limitador.consumir("ip", dos)).isEqualTo(Duration.ofMinutes(1));
        assertThat(limitador.consumir("otra-ip", dos)).isZero();  // cada IP cuenta aparte
    }

    @Test
    void leeElMismoFormatoQueElPanel() {
        assertThat(LimitadorDeSolicitudes.Limite.de("10/min"))
                .isEqualTo(new LimitadorDeSolicitudes.Limite(10, Duration.ofMinutes(1)));
        assertThat(LimitadorDeSolicitudes.Limite.de("5/hour").periodo()).isEqualTo(Duration.ofHours(1));
        assertThatThrownBy(() -> LimitadorDeSolicitudes.Limite.de("10 por minuto"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
