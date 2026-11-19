package com.pikafit.usuario.socio;

import static org.assertj.core.api.Assertions.assertThat;

import com.pikafit.usuario.PruebaIntegracion;
import com.pikafit.usuario.correo.api.CorreoCodigo;
import com.pikafit.usuario.cuenta.application.service.SolicitudesCodigoService;
import java.util.List;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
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
    }

    @Test
    void cambiaNombresYTelefonoPeroNuncaElCorreo() throws Exception {
        MvcResult respuesta = patch("/api/v1/socios/yo",
                "{\"nombres\":\"  Luis   Alberto \",\"telefono\":\"987 111-222\",\"correo\":\"otro@gmail.com\"}", acceso);
        assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
        assertThat((String) leer(respuesta, "$.nombres")).isEqualTo("Luis Alberto");
        assertThat((String) leer(respuesta, "$.telefono")).isEqualTo("987111222");
        Document guardado = mongo.getCollection("socios").find(new Document("_id", socioId)).first();
        assertThat(guardado.getString("correo")).isEqualTo(CORREO);
        assertThat(guardado.getString("nombres")).isEqualTo("Luis Alberto");
        assertThat(guardado.getString("dni")).isNotBlank();  // el resto del documento del panel sigue igual
        assertThat(guardado.getString("plan_nombre")).isEqualTo("Mensual");
    }

    @Test
    void validaLosDatos() throws Exception {
        MvcResult respuesta = patch("/api/v1/socios/yo",
                "{\"nombres\":\"Luis3\",\"apellidos\":\"   \",\"telefono\":\"12\"}", acceso);
        assertThat(estado(respuesta)).isEqualTo(400);
        assertThat((List<String>) leer(respuesta, "$.errors.nombres")).containsExactly("Usa solo letras y espacios.");
        respuesta = patch("/api/v1/socios/yo", "{\"apellidos\":\"   \",\"telefono\":\"12\"}", acceso);
        assertThat((List<String>) leer(respuesta, "$.errors.apellidos")).containsExactly("Ingresa tus apellidos.");
        assertThat((List<String>) leer(respuesta, "$.errors.telefono")).isNotEmpty();
    }
}
