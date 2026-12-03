package com.pikafit.usuario.gimnasio;

import static org.assertj.core.api.Assertions.assertThat;

import com.pikafit.usuario.PruebaIntegracion;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Lo que el socio ve del gimnasio (fase 5): membresía, planes, sedes, máquinas de su sede, comunicados e inicio.
 * Los datos se insertan como los guarda el panel.
 */
class GimnasioTests extends PruebaIntegracion {

    private static final String CORREO = "rosa.quispe@gmail.com";

    private ObjectId surco;
    private ObjectId miraflores;
    private ObjectId socioId;
    private ObjectId mensual;
    private String acceso;

    @BeforeEach
    void preparar() throws Exception {
        surco = sedeCompleta("PikaFit Surco", 6, 22);
        miraflores = sedeCompleta("PikaFit Miraflores", 5, 23);
        cambiar("sedes", sedeCompleta("PikaFit Cerrada", 6, 22), new Document("activa", false));
        cambiar("sedes", sedeCompleta("PikaFit Eliminada", 6, 22), new Document("eliminada", true));
        mensual = plan("Mensual", 1, "meses", "139.00");
        socioId = socio("Rosa María", "Quispe", CORREO, surco);
        cambiar("socios", socioId, new Document("plan_id", mensual));
        acceso = sesionActiva(socioId, CORREO);
    }

    private ObjectId sedeCompleta(String nombre, int apertura, int cierre) {
        return insertar("sedes", new Document("nombre", nombre).append("descripcion", "Sede de prueba")
                .append("direccion", "Av. Primavera 123").append("departamento", "Lima").append("provincia", "Lima")
                .append("distrito", "Santiago de Surco").append("latitud", -12.1450).append("longitud", -76.9950)
                .append("telefono", "014445555").append("telefono_secundario", "").append("correo", "")
                .append("hora_apertura", hora(apertura)).append("hora_cierre", hora(cierre))
                .append("activa", true).append("principal", false).append("foto", "sede.webp")
                .append("eliminada", false));
    }

    /** Una hora como la guarda el panel: esa hora del 1 de enero del año 1, en UTC. */
    private static Date hora(int hora) {
        return Date.from(Instant.parse("0001-01-01T00:00:00Z").plus(hora, ChronoUnit.HOURS));
    }

    private ObjectId plan(String nombre, int duracion, String unidad, String precio) {
        return insertar("planes", new Document("nombre", nombre).append("descripcion", "")
                .append("duracion", duracion).append("unidad_duracion", unidad)
                .append("precio", new Decimal128(new BigDecimal(precio)))
                .append("beneficios", List.of("Acceso a todas las máquinas")).append("foto", "")
                .append("activo", true).append("eliminado", false));
    }

    private void fechasDelPlan(LocalDate inicio, LocalDate fin) {
        cambiar("socios", socioId, new Document("fecha_inicio", medianoche(inicio)).append("fecha_fin", medianoche(fin)));
    }

    @Nested
    class Membresia {

        @Test
        void vigenteConSuHistorial() throws Exception {
            LocalDate hoy = hoyEnLima();
            fechasDelPlan(hoy.minusDays(5), hoy.plusDays(25));
            insertar("membresias", new Document("socio_id", socioId).append("plan_nombre", "Pase diario")
                    .append("duracion", 1).append("unidad_duracion", "dias")
                    .append("precio", new Decimal128(new BigDecimal("15.00")))
                    .append("fecha_inicio", medianoche(hoy.minusDays(40))).append("fecha_fin", medianoche(hoy.minusDays(40)))
                    .append("tipo", "alta"));
            insertar("membresias", new Document("socio_id", socioId).append("plan_nombre", "Mensual")
                    .append("duracion", 1).append("unidad_duracion", "meses")
                    .append("precio", new Decimal128(new BigDecimal("1139.5")))
                    .append("fecha_inicio", medianoche(hoy.minusDays(5))).append("fecha_fin", medianoche(hoy.plusDays(25)))
                    .append("tipo", "renovacion"));

            MvcResult respuesta = get("/api/v1/membresia", acceso);
            assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
            assertThat((String) leer(respuesta, "$.actual.estado")).isEqualTo("vigente");
            assertThat((String) leer(respuesta, "$.actual.estado_texto")).isEqualTo("Activo");
            assertThat((String) leer(respuesta, "$.actual.detalle")).startsWith("Vigente hasta el ");
            assertThat((Integer) leer(respuesta, "$.actual.dias_restantes")).isEqualTo(25);
            assertThat((String) leer(respuesta, "$.actual.fecha_fin")).isEqualTo(hoy.plusDays(25).toString());
            assertThat((List<String>) leer(respuesta, "$.historial[*].tipo")).containsExactly("Renovación", "Alta");
            assertThat((List<String>) leer(respuesta, "$.historial[*].precio_texto"))
                    .containsExactly("S/ 1,139.50", "S/ 15.00");
            assertThat((List<String>) leer(respuesta, "$.historial[*].duracion_texto")).containsExactly("1 mes", "1 día");
        }

        @Test
        void porVencerVencidaYPorIniciar() throws Exception {
            LocalDate hoy = hoyEnLima();
            fechasDelPlan(hoy.minusDays(20), hoy.plusDays(3));  // aviso por defecto: 7 días
            MvcResult porVencer = get("/api/v1/membresia", acceso);
            assertThat((String) leer(porVencer, "$.actual.estado")).isEqualTo("por_vencer");
            assertThat((String) leer(porVencer, "$.actual.detalle")).isEqualTo("Vence en 3 días");
            assertThat((String) leer(porVencer, "$.actual.mensaje"))
                    .isEqualTo("Tu plan está por vencer. Acércate a tu sede para renovar tu plan.");

            parametro("dias_aviso_vencimiento_membresia", 2);  // el panel acorta el aviso
            assertThat((String) leer(get("/api/v1/membresia", acceso), "$.actual.estado")).isEqualTo("vigente");

            fechasDelPlan(hoy.minusDays(31), hoy.minusDays(1));
            MvcResult vencida = get("/api/v1/membresia", acceso);
            assertThat((String) leer(vencida, "$.actual.estado")).isEqualTo("vencida");
            assertThat((String) leer(vencida, "$.actual.detalle")).startsWith("Venció el ");
            assertThat(vencida.getResponse().getContentAsString()).doesNotContain("dias_restantes");

            fechasDelPlan(hoy.plusDays(2), hoy.plusDays(32));
            assertThat((String) leer(get("/api/v1/membresia", acceso), "$.actual.estado")).isEqualTo("por_iniciar");

            fechasDelPlan(hoy.minusDays(29), hoy);
            assertThat((String) leer(get("/api/v1/membresia", acceso), "$.actual.detalle")).isEqualTo("Vence hoy");
        }
    }

    @Test
    void planesDelMasCortoAlMasLargoConElMio() throws Exception {
        plan("Anual", 12, "meses", "1200");
        plan("Pase diario", 1, "dias", "15");
        cambiar("planes", plan("Promo vieja", 2, "meses", "99"), new Document("activo", false));
        MvcResult respuesta = get("/api/v1/planes", acceso);
        assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
        assertThat((List<String>) leer(respuesta, "$[*].nombre")).containsExactly("Pase diario", "Mensual", "Anual");
        assertThat((List<String>) leer(respuesta, "$[*].precio_texto"))
                .containsExactly("S/ 15.00", "S/ 139.00", "S/ 1,200.00");
        assertThat((List<String>) leer(respuesta, "$[*].periodo")).containsExactly("día", "mes", "año");
        assertThat((List<String>) leer(respuesta, "$[*].tipo.texto")).containsExactly("Pase diario", "Mensual", "Anual");
        assertThat((List<Boolean>) leer(respuesta, "$[*].es_mi_plan")).containsExactly(false, true, false);
        // Tarjeta: sin datos del panel sale con el tema claro (y sin icono_url, como los demás nulos)
        assertThat((List<String>) leer(respuesta, "$[*].tema")).containsExactly("claro", "claro", "claro");
    }

    @Test
    void laTarjetaDelPlanSaleComoLaArmaElPanel() throws Exception {
        cambiar("planes", plan("Premium", 6, "meses", "600"), new Document("tema", "oscuro")
                .append("icono", "corona.webp").append("insignia", "Más popular").append("nota", "Rinde al máximo"));
        MvcResult respuesta = get("/api/v1/planes", acceso);
        assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
        assertThat((String) leer(respuesta, "$[1].tema")).isEqualTo("oscuro");
        assertThat((String) leer(respuesta, "$[1].icono_url"))
                .isEqualTo("http://panel.pruebas/api/v1/archivos/planes/corona.webp");
        assertThat((String) leer(respuesta, "$[1].insignia")).isEqualTo("Más popular");
        assertThat((String) leer(respuesta, "$[1].nota")).isEqualTo("Rinde al máximo");
    }

    @Test
    void sedesConLaMiaPrimero() throws Exception {
        MvcResult respuesta = get("/api/v1/sedes", acceso);
        assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
        assertThat((List<String>) leer(respuesta, "$[*].nombre")).containsExactly("PikaFit Surco", "PikaFit Miraflores");
        assertThat((List<Boolean>) leer(respuesta, "$[*].es_mi_sede")).containsExactly(true, false);
        assertThat((List<String>) leer(respuesta, "$[*].horario")).containsExactly("06:00 – 22:00", "05:00 – 23:00");
        assertThat((String) leer(respuesta, "$[0].foto_url"))
                .isEqualTo("http://panel.pruebas/api/v1/archivos/sedes/sede.webp");
        assertThat((String) leer(respuesta, "$[0].mapa_url")).contains("destination=-12.145,-76.995");
    }

    @Nested
    class Maquinas {

        private ObjectId cardio;
        private ObjectId piernas;
        private String qrCaminadora;

        @BeforeEach
        void maquinas() {
            cardio = opcion("categoria", "Cardio", 1);
            ObjectId fuerza = opcion("categoria", "Fuerza guiada", 2);
            piernas = opcion("grupo_muscular", "Piernas", 5);
            ObjectId core = opcion("grupo_muscular", "Core", 7);
            qrCaminadora = "tokenCaminadora123";
            maquina("Caminadora", cardio, List.of(piernas), "bajo", surco, "operativa", qrCaminadora);
            maquina("Prensa de piernas", fuerza, List.of(core, piernas), "alto", surco, "operativa", "tokenPrensa");
            maquina("Elíptica", cardio, List.of(piernas), "bajo", surco, "mantenimiento", "tokenEliptica");
            maquina("Remo", cardio, List.of(core), "moderado", miraflores, "operativa", "tokenRemo");
        }

        private ObjectId opcion(String tipo, String nombre, int orden) {
            return insertar("opciones_maquina", new Document("tipo", tipo).append("nombre", nombre)
                    .append("orden", orden).append("activa", true));
        }

        private void maquina(String nombre, ObjectId categoria, List<ObjectId> grupos, String impacto, ObjectId sede,
                             String estado, String qr) {
            insertar("maquinas", new Document("nombre", nombre).append("marca", "Life Fitness")
                    .append("categoria_id", categoria).append("grupos_ids", grupos).append("impacto", impacto)
                    .append("sede_id", sede).append("estado", estado).append("foto", "").append("qr_token", qr)
                    .append("eliminada", false));
        }

        @Test
        void soloLasOperativasDeMiSede() throws Exception {
            MvcResult respuesta = get("/api/v1/maquinas", acceso);
            assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
            assertThat((List<String>) leer(respuesta, "$.maquinas[*].nombre"))
                    .containsExactly("Caminadora", "Prensa de piernas");
            assertThat((List<String>) leer(respuesta, "$.maquinas[1].grupos")).containsExactly("Piernas", "Core");
            assertThat((String) leer(respuesta, "$.maquinas[1].impacto.texto")).isEqualTo("Alto impacto");
            assertThat((List<String>) leer(respuesta, "$.categorias[*].nombre")).containsExactly("Cardio", "Fuerza guiada");

            String idCardio = leer(respuesta, "$.categorias[0].identificador");
            assertThat((List<String>) leer(get("/api/v1/maquinas?categoria=" + idCardio, acceso), "$.maquinas[*].nombre"))
                    .containsExactly("Caminadora");
        }

        @Test
        void siElPanelLoCambiaDeSedeVeLasDeLaNueva() throws Exception {
            cambiar("socios", socioId, new Document("sede_id", miraflores));
            assertThat((List<String>) leer(get("/api/v1/maquinas", acceso), "$.maquinas[*].nombre"))
                    .containsExactly("Remo");
        }

        @Test
        void escanearElQr() throws Exception {
            MvcResult propia = get("/api/v1/maquinas/qr?codigo=pikafit:maquina:" + qrCaminadora, acceso);
            assertThat(estado(propia)).isEqualTo(200);
            assertThat((String) leer(propia, "$.nombre")).isEqualTo("Caminadora");
            assertThat((String) leer(propia, "$.categoria")).isEqualTo("Cardio");

            MvcResult otraSede = get("/api/v1/maquinas/qr?codigo=pikafit:maquina:tokenRemo", acceso);
            assertThat(estado(otraSede)).isEqualTo(404);
            assertThat((String) leer(otraSede, "$.message")).isEqualTo("Esta máquina no es de tu sede.");
            MvcResult enMantenimiento = get("/api/v1/maquinas/qr?codigo=tokenEliptica", acceso);
            assertThat(estado(enMantenimiento)).isEqualTo(409);
            assertThat((String) leer(enMantenimiento, "$.message")).isEqualTo("Esta máquina no está disponible por ahora.");
            assertThat(estado(get("/api/v1/maquinas/qr?codigo=https://otro.sitio", acceso))).isEqualTo(404);
        }
    }

    @Nested
    class Comunicados {

        @BeforeEach
        void comunicados() {
            Instant ahora = Instant.now();
            comunicado("Feriado largo", null, ahora.minus(2, ChronoUnit.DAYS), null, false, false);
            comunicado("Clase de spinning", surco, ahora.minus(1, ChronoUnit.DAYS), null, false, false);
            comunicado("Solo Miraflores", miraflores, ahora.minus(1, ChronoUnit.HOURS), null, false, false);
            comunicado("Borrador", null, null, null, true, false);
            comunicado("Programado", null, ahora.plus(1, ChronoUnit.DAYS), null, false, false);
            comunicado("Ya terminó", null, ahora.minus(5, ChronoUnit.DAYS), ahora.minus(1, ChronoUnit.DAYS), false, false);
            comunicado("Archivado", surco, ahora.minus(3, ChronoUnit.DAYS), null, false, true);
        }

        private void comunicado(String titulo, ObjectId sede, Instant publicacion, Instant hasta, boolean borrador,
                                boolean archivado) {
            insertar("comunicados", new Document("titulo", titulo).append("mensaje", "Detalle de " + titulo)
                    .append("tipo", "evento").append("foto", "").append("sede_id", sede).append("borrador", borrador)
                    .append("fecha_publicacion", publicacion == null ? null : Date.from(publicacion))
                    .append("visible_hasta", hasta == null ? null : Date.from(hasta)).append("archivado", archivado)
                    .append("notificar", false).append("autor_id", new ObjectId()));
        }

        private void avisar(String titulo, ObjectId sede, Instant publicacion, boolean borrador) {
            insertar("comunicados", new Document("titulo", titulo).append("mensaje", "Detalle de " + titulo)
                    .append("tipo", "aviso").append("foto", "").append("sede_id", sede).append("borrador", borrador)
                    .append("fecha_publicacion", publicacion == null ? null : Date.from(publicacion))
                    .append("visible_hasta", null).append("archivado", false).append("notificar", true)
                    .append("autor_id", new ObjectId()));
        }

        @Test
        void avisaUnaVezLosNuevosConAvisoParaMiSedeOTodas() throws Exception {
            Instant ahora = Instant.now();
            avisar("Promo de verano", null, ahora.minus(10, ChronoUnit.MINUTES), false);
            avisar("Mantenimiento en Surco", surco, ahora.minus(5, ChronoUnit.MINUTES), false);
            avisar("Aviso de Miraflores", miraflores, ahora.minus(5, ChronoUnit.MINUTES), false);
            avisar("Borrador con aviso", null, null, true);
            avisar("Programado con aviso", null, ahora.plus(1, ChronoUnit.HOURS), false);
            avisar("De hace dos días", null, ahora.minus(2, ChronoUnit.DAYS), false);

            // La primera consulta del equipo solo marca desde cuándo avisar
            MvcResult inicio = get("/api/v1/comunicados/avisos", acceso);
            assertThat(estado(inicio)).as(inicio.getResponse().getContentAsString()).isEqualTo(200);
            assertThat((List<String>) leer(inicio, "$.comunicados")).isEmpty();
            assertThat((String) leer(inicio, "$.revisado_en")).isNotBlank();

            MvcResult nuevos = get("/api/v1/comunicados/avisos?desde=" + ahora.minus(3, ChronoUnit.DAYS), acceso);
            assertThat(estado(nuevos)).as(nuevos.getResponse().getContentAsString()).isEqualTo(200);
            assertThat((List<String>) leer(nuevos, "$.comunicados[*].titulo"))
                    .containsExactly("Promo de verano", "Mantenimiento en Surco");
            String revisado = leer(nuevos, "$.revisado_en");
            assertThat((List<String>) leer(get("/api/v1/comunicados/avisos?desde=" + revisado, acceso),
                    "$.comunicados")).isEmpty();
        }

        @Test
        void cuentaLosNoLeidosHastaQueAbreSusComunicados() throws Exception {
            Instant ahora = Instant.now();
            avisar("De otra sede", miraflores, ahora.minus(5, ChronoUnit.MINUTES), false);
            avisar("Borrador", null, null, true);
            avisar("De hace dos meses", null, ahora.minus(60, ChronoUnit.DAYS), false);
            // Los dos publicados del inicio (su sede y todas); los de otra sede, borradores y antiguos no cuentan
            assertThat((Integer) leer(get("/api/v1/comunicados/no-leidos", acceso), "$.cantidad")).isEqualTo(2);

            assertThat(estado(post("/api/v1/comunicados/vistos", "", acceso))).isEqualTo(204);
            assertThat((Integer) leer(get("/api/v1/comunicados/no-leidos", acceso), "$.cantidad")).isZero();

            Thread.sleep(10);
            avisar("Recién publicado", surco, Instant.now(), false);
            assertThat((Integer) leer(get("/api/v1/comunicados/no-leidos", acceso), "$.cantidad")).isEqualTo(1);
        }

        @Test
        void soloLosPublicadosParaMiSedeOTodas() throws Exception {
            MvcResult respuesta = get("/api/v1/comunicados", acceso);
            assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
            assertThat((List<String>) leer(respuesta, "$.comunicados[*].titulo"))
                    .containsExactly("Clase de spinning", "Feriado largo");
            assertThat((List<Boolean>) leer(respuesta, "$.comunicados[*].para_todas_las_sedes"))
                    .containsExactly(false, true);
            assertThat((String) leer(respuesta, "$.comunicados[0].tipo_texto")).isEqualTo("Evento");
            assertThat((Boolean) leer(respuesta, "$.hay_mas")).isFalse();

            String identificador = leer(respuesta, "$.comunicados[0].identificador");
            assertThat((String) leer(get("/api/v1/comunicados/" + identificador, acceso), "$.mensaje"))
                    .isEqualTo("Detalle de Clase de spinning");
        }

        @Test
        void unoDeOtraSedeNoSeAbre() throws Exception {
            cambiar("socios", socioId, new Document("sede_id", miraflores));
            String deMiraflores = leer(get("/api/v1/comunicados", acceso), "$.comunicados[0].identificador");
            cambiar("socios", socioId, new Document("sede_id", surco));
            assertThat(estado(get("/api/v1/comunicados/" + deMiraflores, acceso))).isEqualTo(404);
        }

        @Test
        void elInicioReuneTodo() throws Exception {
            MvcResult respuesta = get("/api/v1/inicio", acceso);
            assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
            assertThat((String) leer(respuesta, "$.saludo")).isEqualTo("Hola, Rosa");
            assertThat((String) leer(respuesta, "$.membresia.plan")).isEqualTo("Mensual");
            assertThat((String) leer(respuesta, "$.membresia.estado")).isEqualTo("vigente");
            assertThat((String) leer(respuesta, "$.sede.nombre")).isEqualTo("PikaFit Surco");
            assertThat((String) leer(respuesta, "$.sede.horario")).isEqualTo("06:00 – 22:00");
            assertThat((String) leer(respuesta, "$.resultados.estado")).isEqualTo("pendiente");
            assertThat((List<String>) leer(respuesta, "$.comunicados[*].titulo"))
                    .containsExactly("Clase de spinning", "Feriado largo");
        }
    }

    @Test
    void todoExigeSesion() throws Exception {
        for (String ruta : List.of("/api/v1/inicio", "/api/v1/membresia", "/api/v1/planes", "/api/v1/sedes",
                "/api/v1/maquinas", "/api/v1/comunicados")) {
            assertThat(estado(get(ruta, "token-falso"))).as(ruta).isEqualTo(401);
        }
    }
}
