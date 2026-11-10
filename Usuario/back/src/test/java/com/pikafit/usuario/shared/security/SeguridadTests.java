package com.pikafit.usuario.shared.security;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Reglas de acceso de la API completa (con la cadena de seguridad real). */
@SpringBootTest
@ActiveProfiles("test")
class SeguridadTests {

    @Autowired
    private WebApplicationContext contexto;

    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }

    @Test
    void sinSesionRespondeNoAutenticadoConElFormatoUnico() throws Exception {
        mvc.perform(get("/api/v1/socios/yo"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTENTICADO"))
                .andExpect(jsonPath("$.path").value("/api/v1/socios/yo"));
    }

    @Test
    void laSaludDelServicioEsPublica() throws Exception {
        // La sonda de vida no depende de Mongo: el contenedor o el balanceador saben si la app está viva
        mvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void elContratoOpenApiEstaDisponible() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("PikaFit · API del socio"))
                .andExpect(jsonPath("$.components.securitySchemes.sesion.scheme").value("bearer"));
    }

    @Test
    void elFrontDeUsuarioPuedeLlamarALaApi() throws Exception {
        mvc.perform(options("/api/v1/socios/yo")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));
    }

    @Test
    void otroOrigenWebNoPuede() throws Exception {
        mvc.perform(options("/api/v1/socios/yo")
                        .header("Origin", "https://otro-sitio.com")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
}
