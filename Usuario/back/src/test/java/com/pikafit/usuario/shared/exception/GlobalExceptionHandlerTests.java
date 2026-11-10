package com.pikafit.usuario.shared.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Todos los errores salen con el mismo formato que la API del panel y sin detalles técnicos. */
class GlobalExceptionHandlerTests {

    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-11-24T15:30:45.123Z"), ZoneOffset.UTC);

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new ControladorDePrueba())
            .setControllerAdvice(new GlobalExceptionHandler(RELOJ))
            .build();

    @Test
    void unErrorDelNegocioSaleConSuCodigoYFormato() throws Exception {
        mvc.perform(get("/prueba/no-encontrado"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.timestamp").value("2026-11-24T15:30:45Z"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value(Mensajes.NO_ENCONTRADO))
                .andExpect(jsonPath("$.path").value("/prueba/no-encontrado"))
                .andExpect(jsonPath("$.codigo").value("NO_ENCONTRADO"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void losErroresDeCampoUsanElNombreDelJson() throws Exception {
        mvc.perform(post("/prueba/datos").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"))
                .andExpect(jsonPath("$.errors.nombre_completo[0]").value("Ingresa tu nombre."));
    }

    @Test
    void unDatoDuplicadoVaBajoSuCampo() throws Exception {
        mvc.perform(get("/prueba/duplicado"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("DATO_DUPLICADO"))
                .andExpect(jsonPath("$.errors.telefono[0]").value("Ese teléfono ya está registrado."));
    }

    @Test
    void unJsonMalEscritoNoRompeLaApi() throws Exception {
        mvc.perform(post("/prueba/datos").contentType(MediaType.APPLICATION_JSON).content("{nombre"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("PETICION_INVALIDA"));
    }

    @Test
    void loInesperadoNoMuestraDetallesTecnicos() throws Exception {
        mvc.perform(get("/prueba/inesperado"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.codigo").value("ERROR_INTERNO"))
                .andExpect(jsonPath("$.message").value(Mensajes.ERROR_INTERNO));
    }

    @Test
    void convierteNombresASnakeCase() {
        assertThat(GlobalExceptionHandler.aSnakeCase("fechaFin")).isEqualTo("fecha_fin");
        assertThat(GlobalExceptionHandler.aSnakeCase("nombre")).isEqualTo("nombre");
    }

    record Datos(@NotBlank(message = "Ingresa tu nombre.") String nombreCompleto) {
    }

    @RestController
    static class ControladorDePrueba {

        @GetMapping("/prueba/no-encontrado")
        void noEncontrado() {
            throw new NoEncontradoException();
        }

        @GetMapping("/prueba/duplicado")
        void duplicado() {
            throw new DatoDuplicadoException("telefono", "Ese teléfono ya está registrado.");
        }

        @PostMapping("/prueba/datos")
        void datos(@Valid @RequestBody Datos datos) {
            // Solo valida el cuerpo
        }

        @GetMapping("/prueba/inesperado")
        void inesperado() {
            throw new IllegalStateException("detalle interno que el cliente no debe ver");
        }
    }
}
