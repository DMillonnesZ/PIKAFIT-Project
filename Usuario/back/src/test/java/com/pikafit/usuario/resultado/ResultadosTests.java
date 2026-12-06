package com.pikafit.usuario.resultado;

import static org.assertj.core.api.Assertions.assertThat;

import com.pikafit.usuario.PruebaIntegracion;
import com.pikafit.usuario.resultado.application.service.ResultadosService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

/** El socio sube los PDF de su chequeo (obligatorio para entrar), los ve, los borra y nadie más llega a ellos. */
class ResultadosTests extends PruebaIntegracion {

    private static final String CORREO = "carla.rojas@gmail.com";
    private static final String RUTA = "/api/v1/resultados";
    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    private ObjectId sede;
    private String acceso;

    @BeforeEach
    void entrar() throws Exception {
        sede = sede("PikaFit Lince");
        acceso = sesionActiva(socio("Carla", "Rojas", CORREO, sede), CORREO);
    }

    private static MockMultipartFile pdf(String nombre, int bytes) {
        byte[] contenido = new byte[bytes];
        Arrays.fill(contenido, (byte) ' ');
        byte[] inicio = "%PDF-1.7\n".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(inicio, 0, contenido, 0, Math.min(inicio.length, bytes));
        return new MockMultipartFile("archivos", nombre, "application/pdf", contenido);
    }

    @Test
    void sinResultadosLaAppPideSubirlos() throws Exception {
        assertThat((List<String>) leer(get("/api/v1/sesion", acceso), "$.pendientes")).containsExactly("atencion", "resultados");
        MvcResult mios = get(RUTA, acceso);
        assertThat((String) leer(mios, "$.estado")).isEqualTo("pendiente");
        assertThat((String) leer(mios, "$.mensaje")).isEqualTo("Sube los resultados de tu chequeo general para continuar.");
        assertThat((Integer) leer(mios, "$.tamano_maximo_mb")).isEqualTo(10);
        assertThat((Integer) leer(mios, "$.maximo_archivos")).isEqualTo(10);
    }

    @Test
    void subirVariosPdfLosDejaVigentesYQuitaElPendiente() throws Exception {
        MvcResult respuesta = subir(RUTA, acceso, pdf("hemograma.pdf", 2048), pdf("perfil lipídico.PDF", 900_000));
        assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(201);
        assertThat((String) leer(respuesta, "$.estado")).isEqualTo("vigente");
        assertThat((String) leer(respuesta, "$.vigente_hasta"))
                .isEqualTo(LocalDate.now(LIMA).plusDays(90).toString());
        assertThat((List<String>) leer(respuesta, "$.archivos[*].nombre"))
                .containsExactlyInAnyOrder("hemograma.pdf", "perfil lipídico.pdf");
        assertThat((List<String>) leer(respuesta, "$.archivos[*].tamano_texto")).contains("2 KB", "879 KB");
        assertThat((List<String>) leer(respuesta, "$.archivos[*].codigo")).allMatch(c -> c.matches("[0-9a-z]{15}"));
        assertThat((List<?>) leer(get("/api/v1/sesion", acceso), "$.pendientes")).isEmpty();
        // Guardados en GridFS a nombre del socio, sin exponer su _id
        assertThat(mongo.getCollection("resultados_medicos.files").countDocuments()).isEqualTo(2);
        assertThat(respuesta.getResponse().getContentAsString()).doesNotContain("socio_id");
    }

    @Test
    void siUnoNoEsPdfNoSeGuardaNinguno() throws Exception {
        MockMultipartFile imagen = new MockMultipartFile("archivos", "foto.pdf", "application/pdf",
                new byte[] {(byte) 0x89, 'P', 'N', 'G', 1, 2, 3, 4});
        MvcResult respuesta = subir(RUTA, acceso, pdf("hemograma.pdf", 2048), imagen,
                new MockMultipartFile("archivos", "vacio.pdf", "application/pdf", new byte[0]));
        assertThat(estado(respuesta)).isEqualTo(400);
        assertThat((List<String>) leer(respuesta, "$.errors.archivos"))
                .containsExactly("«foto.pdf» no es un PDF.", "«vacio.pdf» está vacío.");
        assertThat(mongo.getCollection("resultados_medicos.files").countDocuments()).isZero();
    }

    @Test
    void respetaLosLimites() throws Exception {
        parametro("archivo_tamano_maximo_mb", 1);
        MvcResult pesado = subir(RUTA, acceso, pdf("tomografia.pdf", 1_100_000));
        assertThat((List<String>) leer(pesado, "$.errors.archivos")).containsExactly("«tomografia.pdf» pesa más de 1 MB.");

        MockMultipartFile[] seis = new MockMultipartFile[6];
        Arrays.setAll(seis, i -> pdf("r" + i + ".pdf", 100));
        assertThat((List<String>) leer(subir(RUTA, acceso, seis), "$.errors.archivos"))
                .containsExactly("Sube como máximo 5 archivos a la vez.");

        subir(RUTA, acceso, pdf("a.pdf", 100), pdf("b.pdf", 100), pdf("c.pdf", 100), pdf("d.pdf", 100), pdf("e.pdf", 100));
        subir(RUTA, acceso, pdf("f.pdf", 100), pdf("g.pdf", 100), pdf("h.pdf", 100), pdf("i.pdf", 100), pdf("j.pdf", 100));
        assertThat((List<String>) leer(subir(RUTA, acceso, pdf("k.pdf", 100)), "$.errors.archivos"))
                .containsExactly("Puedes guardar hasta 10 archivos. Elimina alguno para subir otros.");

        assertThat(estado(subir(RUTA, acceso))).isEqualTo(400);  // sin archivos
    }

    @Test
    void elNombreSeLimpia() throws Exception {
        MvcResult respuesta = subir(RUTA, acceso, pdf("..\\..\\C:\\clinica/<análisis>\u0007.pdf", 100));
        assertThat((List<String>) leer(respuesta, "$.archivos[*].nombre")).containsExactly("análisis.pdf");
    }

    @Test
    void veYBorraSoloLoSuyo() throws Exception {
        byte[] contenido = pdf("hemograma.pdf", 4096).getBytes();
        String codigo = ((List<String>) leer(subir(RUTA, acceso, pdf("hemograma.pdf", 4096)),
                "$.archivos[*].codigo")).getFirst();

        MvcResult archivo = get(RUTA + "/" + codigo + "/archivo", acceso);
        assertThat(estado(archivo)).isEqualTo(200);
        assertThat(archivo.getResponse().getContentType()).isEqualTo("application/pdf");
        assertThat(archivo.getResponse().getHeader("Cache-Control")).contains("no-store");
        assertThat(archivo.getResponse().getContentAsByteArray()).isEqualTo(contenido);

        String otro = "diego.paz@gmail.com";
        String accesoOtro = sesionActiva(socio("Diego", "Paz", otro, sede), otro);
        assertThat(estado(get(RUTA + "/" + codigo + "/archivo", accesoOtro))).isEqualTo(404);
        assertThat(estado(delete(RUTA + "/" + codigo, accesoOtro))).isEqualTo(404);

        // El único archivo no se elimina: sin resultados se le cerraría su espacio
        MvcResult unico = delete(RUTA + "/" + codigo, acceso);
        assertThat(estado(unico)).isEqualTo(409);
        assertThat((String) leer(unico, "$.message")).isEqualTo(ResultadosService.UNICO);
        assertThat(estado(get(RUTA + "/" + codigo + "/archivo", acceso))).isEqualTo(200);

        // Con otro archivo, ya puede eliminarlo
        subir(RUTA, acceso, pdf("perfil-lipidico.pdf", 2048));
        MvcResult borrado = delete(RUTA + "/" + codigo, acceso);
        assertThat(estado(borrado)).isEqualTo(200);
        assertThat((String) leer(borrado, "$.estado")).isEqualTo("vigente");
        assertThat((List<String>) leer(borrado, "$.archivos[*].nombre")).containsExactly("perfil-lipidico.pdf");
        assertThat(estado(get(RUTA + "/" + codigo + "/archivo", acceso))).isEqualTo(404);
    }

    @Test
    void alVencerVuelveAPedirlos() throws Exception {
        subir(RUTA, acceso, pdf("hemograma.pdf", 2048));
        Instant hace100Dias = Instant.now().minus(100, ChronoUnit.DAYS);
        mongo.getCollection("resultados_medicos.files").updateMany(new Document(),
                new Document("$set", new Document("metadata.subido_en", Date.from(hace100Dias))));

        MvcResult mios = get(RUTA, acceso);
        assertThat((String) leer(mios, "$.estado")).isEqualTo("vencido");
        assertThat((String) leer(mios, "$.mensaje")).startsWith("Tus resultados vencieron el ");
        assertThat((List<String>) leer(get("/api/v1/sesion", acceso), "$.pendientes")).containsExactly("atencion", "resultados");

        parametro("resultados_medicos_vigencia_dias", 365);  // el panel amplía la vigencia: vuelven a valer
        assertThat((String) leer(get(RUTA, acceso), "$.estado")).isEqualTo("vigente");
    }

    @Test
    void exigeSesion() throws Exception {
        assertThat(estado(subir(RUTA, "token-falso", pdf("a.pdf", 100)))).isEqualTo(401);
    }
}
