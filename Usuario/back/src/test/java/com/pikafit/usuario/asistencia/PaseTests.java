package com.pikafit.usuario.asistencia;

import static org.assertj.core.api.Assertions.assertThat;

import com.pikafit.usuario.PruebaIntegracion;
import com.pikafit.usuario.shared.util.Tokens;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** Pase QR del socio para registrar su asistencia en la sede (lo lee el panel). */
class PaseTests extends PruebaIntegracion {

    private static final String CORREO = "luis.rojas@gmail.com";

    private ObjectId socioId;
    private String acceso;

    @BeforeEach
    void socioConSesion() throws Exception {
        socioId = socio("Luis", "Rojas", CORREO, sede("PikaFit Surco"));
        acceso = sesionActiva(socioId, CORREO);
        completarChequeo(acceso);
    }

    @Test
    void elPaseDura60SegundosYSoloSeGuardaElHashDelToken() throws Exception {
        MvcResult respuesta = post("/api/v1/pase", "", acceso);
        assertThat(estado(respuesta)).isEqualTo(200);
        String qr = leer(respuesta, "$.qr");
        assertThat(qr).startsWith("pikafit:pase:");
        assertThat(((Number) leer(respuesta, "$.segundos")).longValue()).isEqualTo(60);
        Instant expira = Instant.parse(leer(respuesta, "$.expira_en"));
        assertThat(expira).isBetween(Instant.now().plusSeconds(50), Instant.now().plusSeconds(61));

        Document pase = mongo.getCollection("pases_socio").find(new Document("socio_id", socioId)).first();
        String token = qr.substring("pikafit:pase:".length());
        assertThat(pase.getString("token_hash")).isEqualTo(Tokens.sha256(token)).doesNotContain(token);
        assertThat(pase.get("usado_en")).isNull();
    }

    @Test
    void unPaseNuevoAnulaElAnterior() throws Exception {
        post("/api/v1/pase", "", acceso);
        String segundo = leer(post("/api/v1/pase", "", acceso), "$.qr");
        List<Document> pases = mongo.getCollection("pases_socio").find(new Document("socio_id", socioId))
                .into(new ArrayList<>());
        assertThat(pases).hasSize(1);
        assertThat(pases.getFirst().getString("token_hash"))
                .isEqualTo(Tokens.sha256(segundo.substring("pikafit:pase:".length())));
    }

    @Test
    void sinElChequeoCompletoNoHayPase() throws Exception {
        ObjectId otro = socio("Ana", "Torres", "ana.torres@gmail.com", sede("PikaFit Lince"));
        MvcResult respuesta = post("/api/v1/pase", "", sesionActiva(otro, "ana.torres@gmail.com"));
        assertThat(estado(respuesta)).isEqualTo(403);
        assertThat((String) leer(respuesta, "$.codigo")).isEqualTo("CHEQUEO_PENDIENTE");
        assertThat(mongo.getCollection("pases_socio").countDocuments(new Document("socio_id", otro))).isZero();
    }

    @Test
    void sinSesionNoHayPase() throws Exception {
        assertThat(estado(post("/api/v1/pase", ""))).isEqualTo(401);
    }

    @Test
    void mongoBorraSolosLosPasesVencidos() {
        Document ttl = mongo.getCollection("pases_socio").listIndexes().into(new ArrayList<>()).stream()
                .filter(indice -> "pase_caduca".equals(indice.getString("name"))).findFirst().orElseThrow();
        assertThat(((Number) ttl.get("expireAfterSeconds")).longValue()).isZero();
    }
}
