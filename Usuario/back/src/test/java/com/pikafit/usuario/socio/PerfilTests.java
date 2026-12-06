package com.pikafit.usuario.socio;

import static org.assertj.core.api.Assertions.assertThat;

import com.pikafit.usuario.PruebaIntegracion;
import com.pikafit.usuario.correo.api.CorreoCodigo;
import com.pikafit.usuario.cuenta.application.service.SolicitudesCodigoService;
import java.util.Arrays;
import java.util.List;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

/** El socio ve su perfil y cambia solo nombres, apellidos y teléfono; nunca el correo. */
class PerfilTests extends PruebaIntegracion {

    private static final String CORREO = "luis.huaman@gmail.com";

    @Autowired
    private SolicitudesCodigoService solicitudes;

    private ObjectId socioId;
    private String acceso;

    @BeforeEach
    void entrar() throws Exception {
        socioId = socio("Luis", "Huamán", CORREO, sede("PikaFit Surco"));
        solicitarCodigo(socioId, "alta");
        solicitudes.atenderPendientes();
        String codigo = correos.ultimo(CORREO).map(CorreoCodigo::codigo).orElseThrow();
        String autorizacion = leer(post("/api/v1/auth/activacion/verificacion",
                "{\"correo\":\"" + CORREO + "\",\"codigo\":\"" + codigo + "\"}"), "$.autorizacion");
        acceso = leer(post("/api/v1/auth/activacion", "{\"autorizacion\":\"" + autorizacion
                + "\",\"contrasena\":\"Gimnasio-Seguro-2026\",\"acepta_terminos\":true}"), "$.token_acceso");
        completarChequeo(acceso);
    }

    @Test
    void veSuPerfilConSedeYMembresia() throws Exception {
        MvcResult perfil = get("/api/v1/socios/yo", acceso);
        assertThat(estado(perfil)).isEqualTo(200);
        assertThat((String) leer(perfil, "$.correo")).isEqualTo(CORREO);
        assertThat((String) leer(perfil, "$.sede.nombre")).isEqualTo("PikaFit Surco");
        assertThat((String) leer(perfil, "$.sede.identificador")).startsWith("pikafit-surco-");
        assertThat((String) leer(perfil, "$.identificador")).startsWith("luis-huaman-");
        assertThat((String) leer(perfil, "$.membresia.plan")).isEqualTo("Mensual");
        assertThat((String) leer(perfil, "$.membresia.fecha_fin")).matches("\\d{4}-\\d{2}-\\d{2}");
        assertThat((Boolean) leer(perfil, "$.membresia.vigente")).isTrue();
        // Sin ficha, sus datos no vienen
        assertThat(perfil.getResponse().getContentAsString()).doesNotContain("peso_kg", "foto_url", "imc");
    }

    @Test
    void soloCambiaSuTelefonoNuncaNombresNiCorreo() throws Exception {
        MvcResult respuesta = patch("/api/v1/socios/yo", "{\"telefono\":\"987 111-222\",\"nombres\":\"Otro\","
                + "\"correo\":\"otro@gmail.com\"}", acceso);
        assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
        assertThat((String) leer(respuesta, "$.telefono")).isEqualTo("987111222");
        Document guardado = mongo.getCollection("socios").find(new Document("_id", socioId)).first();
        assertThat(guardado.getString("correo")).isEqualTo(CORREO);
        assertThat(guardado.getString("nombres")).isEqualTo("Luis");
        assertThat(guardado.getString("telefono")).isEqualTo("987111222");
        assertThat(guardado.getString("plan_nombre")).isEqualTo("Mensual");  // el resto del documento sigue igual

        // Vacío lo quita
        assertThat((String) leer(patch("/api/v1/socios/yo", "{\"telefono\":\"\"}", acceso), "$.telefono")).isEmpty();
    }

    @Test
    void validaElTelefono() throws Exception {
        MvcResult respuesta = patch("/api/v1/socios/yo", "{\"telefono\":\"12\"}", acceso);
        assertThat(estado(respuesta)).isEqualTo(400);
        assertThat((List<String>) leer(respuesta, "$.errors.telefono")).isNotEmpty();
        assertThat(estado(patch("/api/v1/socios/yo", "{}", acceso))).isEqualTo(400);
        // Solo 9 dígitos: ni letras, ni 8 ni 10 números
        for (String invalido : new String[] {"98765432a", "98765432", "9876543210", "+51 9876 5432"}) {
            assertThat(estado(patch("/api/v1/socios/yo", "{\"telefono\":\"" + invalido + "\"}", acceso)))
                    .as(invalido).isEqualTo(400);
        }
        // El +51 se acepta y se guarda solo el número
        assertThat((String) leer(patch("/api/v1/socios/yo", "{\"telefono\":\"+51 987 654 321\"}", acceso),
                "$.telefono")).isEqualTo("987654321");
    }

    @Test
    void guardaSuFichaYCalculaEdadEImc() throws Exception {
        String nacimiento = hoyEnLima().minusYears(28).toString();
        MvcResult respuesta = patch("/api/v1/socios/yo", "{\"telefono\":\"987654321\",\"fecha_nacimiento\":\""
                + nacimiento + "\",\"peso_kg\":64.04,\"altura_cm\":168,\"objetivo\":\"hipertrofia\","
                + "\"alergias\":\"  Maní   y mariscos \"}", acceso);
        assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
        assertThat((Integer) leer(respuesta, "$.edad")).isEqualTo(28);
        assertThat((Double) leer(respuesta, "$.peso_kg")).isEqualTo(64.0);
        assertThat((Double) leer(respuesta, "$.imc")).isEqualTo(22.7);
        assertThat((String) leer(respuesta, "$.objetivo")).isEqualTo("hipertrofia");
        assertThat((String) leer(respuesta, "$.alergias")).isEqualTo("Maní y mariscos");
        Document ficha = mongo.getCollection("perfiles_socio").find(new Document("socio_id", socioId)).first();
        assertThat(ficha.getInteger("altura_cm")).isEqualTo(168);

        // Vacío quita el dato
        MvcResult sinPeso = patch("/api/v1/socios/yo", "{\"telefono\":\"987654321\",\"altura_cm\":168}", acceso);
        assertThat(sinPeso.getResponse().getContentAsString()).doesNotContain("peso_kg", "imc", "alergias");
    }

    @Test
    void validaLaFicha() throws Exception {
        MvcResult respuesta = patch("/api/v1/socios/yo", "{\"telefono\":\"987654321\",\"fecha_nacimiento\":\""
                + hoyEnLima().plusDays(1) + "\",\"peso_kg\":10,\"altura_cm\":300,\"objetivo\":\"volar\"}", acceso);
        assertThat(estado(respuesta)).isEqualTo(400);
        assertThat((List<String>) leer(respuesta, "$.errors.fecha_nacimiento")).isNotEmpty();
        assertThat((List<String>) leer(respuesta, "$.errors.peso_kg")).isNotEmpty();
        assertThat((List<String>) leer(respuesta, "$.errors.altura_cm")).isNotEmpty();
        assertThat((List<String>) leer(respuesta, "$.errors.objetivo")).isNotEmpty();
        assertThat(mongo.getCollection("perfiles_socio").countDocuments()).isZero();
    }

    @Test
    void subeYQuitaSuFoto() throws Exception {
        byte[] png = Arrays.copyOf(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'}, 64);
        MvcResult subida = subir("/api/v1/socios/yo/foto", acceso, new MockMultipartFile("foto", "yo.png", "image/png", png));
        assertThat(estado(subida)).as(subida.getResponse().getContentAsString()).isEqualTo(200);
        assertThat((String) leer(subida, "$.foto_url")).startsWith("data:image/png;base64,");

        // La ficha guardada después conserva la foto
        patch("/api/v1/socios/yo", "{\"telefono\":\"987654321\",\"peso_kg\":70}", acceso);
        assertThat((String) leer(get("/api/v1/socios/yo", acceso), "$.foto_url")).startsWith("data:image/png");

        MvcResult texto = subir("/api/v1/socios/yo/foto", acceso,
                new MockMultipartFile("foto", "yo.png", "image/png", "no es foto".getBytes()));
        assertThat(estado(texto)).isEqualTo(400);
        MvcResult pesada = subir("/api/v1/socios/yo/foto", acceso,
                new MockMultipartFile("foto", "yo.png", "image/png", Arrays.copyOf(png, 1024 * 1024 + 1)));
        assertThat(estado(pesada)).isEqualTo(400);

        assertThat(estado(delete("/api/v1/socios/yo/foto", acceso))).isEqualTo(200);
        MvcResult sinFoto = get("/api/v1/socios/yo", acceso);
        assertThat(sinFoto.getResponse().getContentAsString()).doesNotContain("foto_url");
        assertThat((Double) leer(sinFoto, "$.peso_kg")).isEqualTo(70.0);
    }
}
