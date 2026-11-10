package com.pikafit.usuario;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import com.jayway.jsonpath.JsonPath;
import com.pikafit.usuario.cuenta.application.ErroresCuenta;
import com.pikafit.usuario.cuenta.application.VerificadorGoogle;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Date;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.mongodb.MongoDBContainer;

/**
 * Base de las pruebas con la aplicación completa y un Mongo real. Por defecto levanta Mongo en un contenedor
 * (Docker Desktop en local, Docker en Jenkins); con la variable MONGO_PRUEBAS_URI usa ese Mongo en su lugar.
 * Los documentos del panel (socios, sedes) se insertan con la misma forma que los guarda Django.
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(PruebaIntegracion.Dobles.class)
public abstract class PruebaIntegracion {

    private static final String[] COLECCIONES = {
        "socios", "sedes", "cuentas_socio", "sesiones_socio", "solicitudes_codigo_socio"};
    private static MongoDBContainer contenedor;

    @Autowired
    protected WebApplicationContext contexto;
    @Autowired
    protected MongoTemplate mongo;
    @Autowired
    protected CorreosCapturados correos;
    protected MockMvc mvc;

    @DynamicPropertySource
    static void mongoDePruebas(DynamicPropertyRegistry registro) {
        String externo = System.getenv("MONGO_PRUEBAS_URI");
        if (externo != null && !externo.isBlank()) {
            registro.add("spring.mongodb.uri", () -> externo);
            return;
        }
        synchronized (PruebaIntegracion.class) {
            if (contenedor == null) {
                contenedor = new MongoDBContainer("mongo:8");
                contenedor.start();
            }
        }
        registro.add("spring.mongodb.uri", () -> contenedor.getReplicaSetUrl("pikafit_pruebas"));
    }

    @BeforeEach
    void prepararBase() {
        for (String coleccion : COLECCIONES) {
            mongo.remove(new Query(), coleccion);  // vacía sin borrar los índices
        }
        correos.limpiar();
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }

    // Datos del panel
    protected ObjectId sede(String nombre) {
        Document sede = new Document("codigo", codigo()).append("nombre", nombre).append("activa", true)
                .append("eliminada", false).append("principal", false);
        mongo.insert(sede, "sedes");
        return sede.getObjectId("_id");
    }

    protected ObjectId socio(String nombres, String apellidos, String correo, ObjectId sedeId) {
        LocalDate hoy = LocalDate.now(ZoneOffset.UTC);
        Document socio = new Document("codigo", codigo()).append("nombres", nombres).append("apellidos", apellidos)
                .append("dni", String.valueOf(40_000_000 + (int) (Math.random() * 9_999_999)))
                .append("correo", correo).append("telefono", "987654321").append("sede_id", sedeId)
                .append("activo", true).append("plan_id", new ObjectId()).append("plan_nombre", "Mensual")
                .append("fecha_inicio", medianoche(hoy)).append("fecha_fin", medianoche(hoy.plusDays(30)))
                .append("fecha_creacion", new Date()).append("fecha_actualizacion", new Date());
        mongo.insert(socio, "socios");
        return socio.getObjectId("_id");
    }

    /** Lo que hace el panel al registrar al socio o con "Reenviar código". */
    protected ObjectId solicitarCodigo(ObjectId socioId, String motivo) {
        Document solicitud = new Document("socio_id", socioId).append("motivo", motivo)
                .append("solicitada_por", "admin0000000001").append("fecha_solicitud", new Date())
                .append("procesando_desde", null).append("atendida_en", null).append("resultado", "");
        mongo.insert(solicitud, "solicitudes_codigo_socio");
        return solicitud.getObjectId("_id");
    }

    protected void desactivarEnElPanel(ObjectId socioId) {
        mongo.getCollection("socios").updateOne(new Document("_id", socioId),
                new Document("$set", new Document("activo", false)));
    }

    // HTTP
    protected MvcResult post(String ruta, String json) throws Exception {
        return ejecutar(MockMvcRequestBuilders.post(ruta).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected MvcResult post(String ruta, String json, String token) throws Exception {
        return ejecutar(MockMvcRequestBuilders.post(ruta).contentType(MediaType.APPLICATION_JSON).content(json)
                .header("Authorization", "Bearer " + token));
    }

    protected MvcResult get(String ruta, String token) throws Exception {
        return ejecutar(MockMvcRequestBuilders.get(ruta).header("Authorization", "Bearer " + token));
    }

    protected MvcResult patch(String ruta, String json, String token) throws Exception {
        return ejecutar(MockMvcRequestBuilders.patch(ruta).contentType(MediaType.APPLICATION_JSON).content(json)
                .header("Authorization", "Bearer " + token));
    }

    private MvcResult ejecutar(MockHttpServletRequestBuilder peticion) throws Exception {
        return mvc.perform(peticion).andReturn();
    }

    protected static <T> T leer(MvcResult respuesta, String ruta) throws Exception {
        return JsonPath.read(respuesta.getResponse().getContentAsString(), ruta);
    }

    protected static int estado(MvcResult respuesta) {
        return respuesta.getResponse().getStatus();
    }

    private static Date medianoche(LocalDate dia) {
        return Date.from(dia.atStartOfDay().toInstant(ZoneOffset.UTC));
    }

    private static String codigo() {
        String alfabeto = "0123456789abcdefghjkmnpqrstvwxyz";
        StringBuilder codigo = new StringBuilder();
        for (int i = 0; i < 15; i++) {
            codigo.append(alfabeto.charAt((int) (Math.random() * alfabeto.length())));
        }
        return codigo.toString();
    }

    protected static Instant ahora() {
        return Instant.now();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Dobles {

        @Bean
        @Primary
        CorreosCapturados correosCapturados() {
            return new CorreosCapturados();
        }

        /** Google de mentira: el token "google|sub|correo" es válido; cualquier otro no. */
        @Bean
        @Primary
        VerificadorGoogle verificadorGoogleDePrueba() {
            return token -> {
                String[] partes = token.split("\\|");
                if (partes.length != 3 || !partes[0].equals("google")) {
                    throw new ErroresCuenta.GoogleInvalido();
                }
                return new VerificadorGoogle.IdentidadGoogle(partes[1], partes[2]);
            };
        }
    }
}
