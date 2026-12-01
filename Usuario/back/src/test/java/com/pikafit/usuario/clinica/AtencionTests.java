package com.pikafit.usuario.clinica;

import static org.assertj.core.api.Assertions.assertThat;

import com.pikafit.usuario.PruebaIntegracion;
import com.pikafit.usuario.shared.util.Tokens;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** Atención en clínica: el socio la pide, la recepción genera el QR en el panel y el socio lo escanea. */
class AtencionTests extends PruebaIntegracion {

    private static final String CORREO = "rosa.diaz@gmail.com";

    private ObjectId socioId;
    private String acceso;
    private String clinica;
    private Document documento;

    @BeforeEach
    void socioConSesion() throws Exception {
        socioId = socio("Rosa", "Díaz", CORREO, sede("PikaFit Lince"));
        acceso = sesionActiva(socioId, CORREO);
        documento = clinica("Clínica San Borja", -12.1, -77.0);
        cambiarClinica(documento, "horario", semanaCompleta(true));  // atiende a cualquier hora en que corra la prueba
        clinica = "clinica-san-borja-" + documento.getString("codigo");
    }

    private MvcResult solicitar() throws Exception {
        return post("/api/v1/clinicas/" + clinica + "/atencion", "", acceso);
    }

    /** Lo que hace el panel cuando la recepción presiona "Generar QR": devuelve el texto del QR. */
    private String qrDeRecepcion(int segundos) {
        String token = Tokens.nuevo();
        mongo.getCollection("atenciones_clinica").updateOne(new Document("socio_id", socioId),
                new Document("$set", new Document("qr", new Document("token_hash", Tokens.sha256(token))
                        .append("expira", Date.from(Instant.now().plusSeconds(segundos)))
                        .append("generado_por", "recep000000001").append("generado_por_nombre", "Rita Recepción"))));
        return "pikafit:atencion:" + token;
    }

    private MvcResult escanear(String qr) throws Exception {
        return post("/api/v1/atencion/escaneo", "{\"qr\":\"" + qr + "\"}", acceso);
    }

    @Test
    void pedirLaAtencionLaDejaPendienteHastaElFinDelDia() throws Exception {
        MvcResult respuesta = solicitar();
        assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(201);
        assertThat((String) leer(respuesta, "$.estado")).isEqualTo("pendiente");
        assertThat((String) leer(respuesta, "$.clinica.nombre")).isEqualTo("Clínica San Borja");
        assertThat((String) leer(respuesta, "$.mensaje")).contains("recepción de Clínica San Borja");
        Instant finDelDia = LocalDate.now(ZoneId.of("America/Lima")).plusDays(1)
                .atStartOfDay(ZoneId.of("America/Lima")).toInstant();
        assertThat(Instant.parse(leer(respuesta, "$.vence_en"))).isEqualTo(finDelDia);
        assertThat(estado(get("/api/v1/atencion", acceso))).isEqualTo(200);
    }

    @Test
    void conLaUbicacionDiceSiYaLlegoALaClinica() throws Exception {
        solicitar();
        MvcResult sinUbicacion = get("/api/v1/atencion", acceso);
        assertThat(sinUbicacion.getResponse().getContentAsString()).doesNotContain("en_la_clinica");
        MvcResult lejos = get("/api/v1/atencion?latitud=-12.12&longitud=-77.03", acceso);  // a unos 4 km
        assertThat((Boolean) leer(lejos, "$.en_la_clinica")).isFalse();
        assertThat((String) leer(lejos, "$.mensaje")).startsWith("Acércate hoy a la recepción");
        MvcResult cerca = get("/api/v1/atencion?latitud=-12.1006&longitud=-77.0004", acceso);  // a unos 80 m
        assertThat((Boolean) leer(cerca, "$.en_la_clinica")).isTrue();
        assertThat((String) leer(cerca, "$.mensaje")).startsWith("Ya estás en Clínica San Borja");
    }

    @Test
    void fueraDeSuHorarioNoSePide() throws Exception {
        cambiarClinica(documento, "horario", semanaCompleta(false));
        MvcResult respuesta = solicitar();
        assertThat(estado(respuesta)).isEqualTo(409);
        assertThat((String) leer(respuesta, "$.message")).startsWith("Clínica San Borja no atiende en este momento");
        assertThat(estado(get("/api/v1/atencion", acceso))).isEqualTo(204);
    }

    @Test
    void soloUnaPendienteYSePuedeCancelar() throws Exception {
        solicitar();
        solicitar();
        assertThat(mongo.getCollection("atenciones_clinica").countDocuments()).isEqualTo(1);
        assertThat(estado(delete("/api/v1/atencion", acceso))).isEqualTo(204);
        assertThat(estado(get("/api/v1/atencion", acceso))).isEqualTo(204);
    }

    @Test
    void escanearElQrDeRecepcionRegistraLaAtencionYQuitaElPendiente() throws Exception {
        assertThat((List<String>) leer(get("/api/v1/sesion", acceso), "$.pendientes"))
                .containsExactly("atencion", "resultados");
        solicitar();
        MvcResult respuesta = escanear(qrDeRecepcion(300));
        assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
        assertThat((String) leer(respuesta, "$.estado")).isEqualTo("atendida");
        Document atencion = mongo.getCollection("atenciones_clinica").find().first();
        assertThat(atencion.getString("estado")).isEqualTo("atendida");
        assertThat(atencion.getDate("atendida_en")).isNotNull();
        assertThat((List<String>) leer(get("/api/v1/sesion", acceso), "$.pendientes")).containsExactly("resultados");
        assertThat(estado(get("/api/v1/atencion", acceso))).isEqualTo(204);  // ya no está pendiente
    }

    @Test
    void unQrVencidoFalsoODeOtroSocioNoSirve() throws Exception {
        solicitar();
        String vencido = qrDeRecepcion(-1);
        assertThat((String) leer(escanear(vencido), "$.codigo")).isEqualTo("DATOS_INVALIDOS");
        qrDeRecepcion(300);
        assertThat(estado(escanear("pikafit:atencion:" + Tokens.nuevo()))).isEqualTo(400);  // no es el de su atención
        assertThat(estado(escanear("https://otra.cosa/qr"))).isEqualTo(400);
        assertThat(mongo.getCollection("atenciones_clinica").find().first().getString("estado")).isEqualTo("pendiente");
    }

    @Test
    void sinAtencionPendienteNoHayNadaQueEscanear() throws Exception {
        assertThat((String) leer(escanear("pikafit:atencion:" + Tokens.nuevo()), "$.codigo"))
                .isEqualTo("OPERACION_NO_PERMITIDA");
    }

    @Test
    void conLaMembresiaVencidaNoPuedePedirla() throws Exception {
        mongo.getCollection("socios").updateOne(new Document("_id", socioId), new Document("$set",
                new Document("fecha_fin", medianoche(LocalDate.now(ZoneId.of("America/Lima")).minusDays(3)))));
        MvcResult respuesta = solicitar();
        assertThat(estado(respuesta)).isEqualTo(409);
        assertThat(mongo.getCollection("atenciones_clinica").countDocuments()).isZero();
    }

    @Test
    void unaClinicaInexistenteDa404() throws Exception {
        assertThat(estado(post("/api/v1/clinicas/no-existe-000000000000000/atencion", "", acceso))).isEqualTo(404);
    }
}
