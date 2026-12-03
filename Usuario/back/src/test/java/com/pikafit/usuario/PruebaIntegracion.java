package com.pikafit.usuario;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import com.jayway.jsonpath.JsonPath;
import com.pikafit.usuario.correo.api.CorreoCodigo;
import com.pikafit.usuario.cuenta.application.exception.ErroresCuenta;
import com.pikafit.usuario.cuenta.application.service.SolicitudesCodigoService;
import com.pikafit.usuario.cuenta.application.port.VerificadorGoogle;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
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
        "socios", "sedes", "cuentas_socio", "sesiones_socio", "solicitudes_codigo_socio", "clinicas", "parametros",
        "resultados_medicos.files", "resultados_medicos.chunks", "planes", "membresias", "maquinas",
        "opciones_maquina", "comunicados", "intentos_acceso_socio", "eventos_seguridad",
        "pases_socio", "atenciones_clinica", "rutinas", "recomendaciones_socio", "perfiles_socio",
        "lecturas_comunicados"};
    private static MongoDBContainer contenedor;

    @Autowired
    protected WebApplicationContext contexto;
    @Autowired
    protected MongoTemplate mongo;
    @Autowired
    protected CorreosCapturados correos;
    @Autowired
    protected RutasDePrueba rutas;
    @Autowired
    protected IaDePrueba ia;
    @Autowired
    private SolicitudesCodigoService solicitudes;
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
        rutas.reiniciar();
        ia.reiniciar();
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }

    // Datos del panel
    protected ObjectId sede(String nombre) {
        Document sede = new Document("codigo", codigo()).append("nombre", nombre).append("activa", true)
                .append("eliminada", false).append("principal", false);
        mongo.insert(sede, "sedes");
        return sede.getObjectId("_id");
    }

    /** Sede con su punto marcado en el mapa. */
    protected ObjectId sede(String nombre, double latitud, double longitud) {
        ObjectId id = sede(nombre);
        mongo.getCollection("sedes").updateOne(new Document("_id", id),
                new Document("$set", new Document("latitud", latitud).append("longitud", longitud)));
        return id;
    }

    /** Clínica activa con horario de lunes a sábado y dos requisitos; sin coordenadas si latitud es null. */
    protected Document clinica(String nombre, Double latitud, Double longitud) {
        List<Document> horario = new ArrayList<>();
        for (String dia : List.of("lunes", "martes", "miercoles", "jueves", "viernes")) {
            horario.add(new Document("dia", dia).append("abierto", true).append("apertura", "08:00")
                    .append("cierre", "18:00"));
        }
        horario.add(new Document("dia", "sabado").append("abierto", true).append("apertura", "08:00")
                .append("cierre", "13:00"));
        horario.add(new Document("dia", "domingo").append("abierto", false).append("apertura", "")
                .append("cierre", ""));
        Document clinica = new Document("codigo", codigo()).append("nombre", nombre).append("ruc", "20123456789")
                .append("descripcion", "Chequeo general").append("direccion", "Av. Larco 123")
                .append("departamento", "Lima").append("provincia", "Lima").append("distrito", "Miraflores")
                .append("latitud", latitud).append("longitud", longitud).append("telefono", "014445555")
                .append("correo", "").append("horario", horario)
                .append("requisitos", List.of("Ayuno de 8 horas.", "Lleva tu DNI."))
                .append("activa", true).append("foto", "").append("eliminada", false)
                .append("fecha_creacion", new Date()).append("fecha_actualizacion", new Date());
        mongo.insert(clinica, "clinicas");
        return clinica;
    }

    /** Toda la semana abierta (00:00 a 23:59) o toda cerrada: para no depender de la hora en que corre la prueba. */
    protected List<Document> semanaCompleta(boolean abierta) {
        return List.of("lunes", "martes", "miercoles", "jueves", "viernes", "sabado", "domingo").stream()
                .map(dia -> new Document("dia", dia).append("abierto", abierta)
                        .append("apertura", abierta ? "00:00" : "").append("cierre", abierta ? "23:59" : ""))
                .toList();
    }

    protected void cambiarClinica(Document clinica, String campo, Object valor) {
        mongo.getCollection("clinicas").updateOne(new Document("_id", clinica.getObjectId("_id")),
                new Document("$set", new Document(campo, valor)));
    }

    /** Lo que guarda el panel cuando el administrador cambia un parámetro en Configuración. */
    protected void parametro(String clave, int valor) {
        mongo.insert(new Document("clave", clave).append("valor", valor).append("fecha_actualizacion", new Date())
                .append("actualizado_por", "admin0000000001"), "parametros");
    }

    protected ObjectId socio(String nombres, String apellidos, String correo, ObjectId sedeId) {
        LocalDate hoy = hoyEnLima();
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

    /** Lo que hace el back cada pocos segundos: atender las solicitudes de código que dejó el panel. */
    protected void solicitudesPendientes() {
        solicitudes.atenderPendientes();
    }

    /** Registra la cuenta del socio de punta a punta (código del panel → activación) y devuelve su token de acceso. */
    protected String sesionActiva(ObjectId socioId, String correo) throws Exception {
        solicitarCodigo(socioId, "alta");
        solicitudes.atenderPendientes();
        String codigo = correos.ultimo(correo).map(CorreoCodigo::codigo).orElseThrow();
        String autorizacion = leer(post("/api/v1/auth/activacion/verificacion",
                "{\"correo\":\"" + correo + "\",\"codigo\":\"" + codigo + "\"}"), "$.autorizacion");
        return leer(post("/api/v1/auth/activacion", "{\"autorizacion\":\"" + autorizacion
                + "\",\"contrasena\":\"Gimnasio-Seguro-2026\",\"acepta_terminos\":true}"), "$.token_acceso");
    }

    protected void desactivarEnElPanel(ObjectId socioId) {
        mongo.getCollection("socios").updateOne(new Document("_id", socioId),
                new Document("$set", new Document("activo", false)));
    }

    // HTTP
    protected MvcResult post(String ruta, String json) throws Exception {
        return ejecutar(MockMvcRequestBuilders.post(ruta).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    /** POST desde otra IP del cliente (por defecto MockMvc usa 127.0.0.1). */
    protected MvcResult postDesde(String ip, String ruta, String json) throws Exception {
        return ejecutar(MockMvcRequestBuilders.post(ruta).contentType(MediaType.APPLICATION_JSON).content(json)
                .with(peticion -> {
                    peticion.setRemoteAddr(ip);
                    return peticion;
                }));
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

    protected MvcResult delete(String ruta, String token) throws Exception {
        return ejecutar(MockMvcRequestBuilders.delete(ruta).header("Authorization", "Bearer " + token));
    }

    /** Envío multipart/form-data, como lo hace la app al subir archivos. */
    protected MvcResult subir(String ruta, String token, MockMultipartFile... archivos) throws Exception {
        MockMultipartHttpServletRequestBuilder peticion = MockMvcRequestBuilders.multipart(ruta);
        for (MockMultipartFile archivo : archivos) {
            peticion.file(archivo);
        }
        return ejecutar(peticion.header("Authorization", "Bearer " + token));
    }

    /**
     * Sube un PDF de resultados: el chequeo general queda completo y se abre el espacio del socio (rutina, coach,
     * pase QR y perfil).
     */
    protected void completarChequeo(String token) throws Exception {
        byte[] contenido = new byte[2048];
        Arrays.fill(contenido, (byte) ' ');
        byte[] inicio = "%PDF-1.7\n".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(inicio, 0, contenido, 0, inicio.length);
        MvcResult respuesta = subir("/api/v1/resultados", token,
                new MockMultipartFile("archivos", "chequeo.pdf", "application/pdf", contenido));
        if (estado(respuesta) != 201) {
            throw new IllegalStateException("No se pudo completar el chequeo: "
                    + respuesta.getResponse().getContentAsString());
        }
    }

    private MvcResult ejecutar(RequestBuilder peticion) throws Exception {
        return mvc.perform(peticion).andReturn();
    }

    protected static <T> T leer(MvcResult respuesta, String ruta) throws Exception {
        return JsonPath.read(respuesta.getResponse().getContentAsString(), ruta);
    }

    protected static int estado(MvcResult respuesta) {
        return respuesta.getResponse().getStatus();
    }

    /** El "hoy" del gimnasio: el back usa la hora de Lima (de noche, en UTC ya es el día siguiente). */
    protected static LocalDate hoyEnLima() {
        return LocalDate.now(ZoneId.of("America/Lima"));
    }

    /** Cambia campos de un documento, como lo haría el panel. */
    protected void cambiar(String coleccion, ObjectId id, Document cambios) {
        mongo.getCollection(coleccion).updateOne(new Document("_id", id), new Document("$set", cambios));
    }

    /** Inserta un documento con su código público y devuelve su _id. */
    protected ObjectId insertar(String coleccion, Document documento) {
        if (!documento.containsKey("codigo")) {
            documento.append("codigo", codigo());
        }
        mongo.insert(documento, coleccion);
        return documento.getObjectId("_id");
    }

    /** Un día como lo guarda el panel: medianoche UTC. */
    protected static Date medianoche(LocalDate dia) {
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

        @Bean
        @Primary
        RutasDePrueba rutasDePrueba() {
            return new RutasDePrueba();
        }

        @Bean
        @Primary
        IaDePrueba iaDePrueba() {
            return new IaDePrueba();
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
