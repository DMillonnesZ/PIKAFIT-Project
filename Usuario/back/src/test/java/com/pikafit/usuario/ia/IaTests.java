package com.pikafit.usuario.ia;

import static org.assertj.core.api.Assertions.assertThat;

import com.pikafit.usuario.IaDePrueba;
import com.pikafit.usuario.PruebaIntegracion;
import com.pikafit.usuario.ia.application.port.ModeloIa;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

/** Rutina de hoy (análisis de los resultados con IA) y Coach IA, con un Gemini de mentira. */
@SuppressWarnings("unchecked")
class IaTests extends PruebaIntegracion {

    private static final String CORREO = "carla.rojas@gmail.com";
    private static final String RECOMENDACION = "/api/v1/rutinas/recomendacion";
    private static final String COACH = "/api/v1/coach/mensajes";
    private static final String RUTINAS = "/api/v1/rutinas";
    private static final String TRANSCRIPCION = "/api/v1/coach/transcripcion";

    private String acceso;
    private String cardio;
    private String saltos;
    private String pierna;
    private String deOtraSede;

    @BeforeEach
    void preparar() throws Exception {
        ObjectId surco = sede("PikaFit Surco");
        ObjectId miraflores = sede("PikaFit Miraflores");
        acceso = sesionActiva(socio("Carla", "Rojas", CORREO, surco), CORREO);
        ObjectId categoriaCardio = insertar("opciones_maquina", new Document("tipo", "categoria")
                .append("nombre", "Cardio").append("orden", 1).append("activa", true));
        ObjectId piernas = insertar("opciones_maquina", new Document("tipo", "grupo_muscular")
                .append("nombre", "Piernas").append("orden", 2).append("activa", true));
        ObjectId caminadora = maquina("Caminadora", categoriaCardio, piernas, "bajo", surco);
        ObjectId cajon = maquina("Cajón pliométrico", categoriaCardio, piernas, "alto", surco);
        cardio = rutina("Cardio suave", "movilidad", "principiante", caminadora, surco, false);
        saltos = rutina("HIIT de saltos", "perdida_grasa", "avanzado", cajon, surco, false);
        pierna = rutina("Pierna pesada", "hipertrofia", "intermedio", caminadora, surco, false);
        deOtraSede = rutina("Remo largo", "movilidad", "principiante", caminadora, miraflores, false);
        rutina("Rutina borrada", "fuerza", "principiante", caminadora, surco, true);
    }

    @Test
    void sinElChequeoCompletoNoEntraAlEspacio() throws Exception {
        MvcResult consulta = get(RECOMENDACION, acceso);
        assertThat(estado(consulta)).isEqualTo(403);
        assertThat((String) leer(consulta, "$.codigo")).isEqualTo("CHEQUEO_PENDIENTE");
        assertThat(estado(post(RECOMENDACION, "{}", acceso))).isEqualTo(403);
        assertThat(estado(get(RUTINAS, acceso))).isEqualTo(403);
        assertThat(estado(coach("{\"mensajes\": [{\"rol\": \"socio\", \"texto\": \"Hola\"}]}"))).isEqualTo(403);
        assertThat(estado(get("/api/v1/socios/yo", acceso))).isEqualTo(403);
        assertThat(ia.pedidos()).isEmpty();

        // Con sus resultados vigentes se abre
        completarChequeo(acceso);
        MvcResult abierta = get(RECOMENDACION, acceso);
        assertThat(estado(abierta)).isEqualTo(200);
        assertThat((Boolean) leer(abierta, "$.con_resultados")).isTrue();
    }

    @Test
    void analizaSusPdfConLasRutinasDelGimnasioYGanaLaRestriccion() throws Exception {
        subir("/api/v1/resultados", acceso, pdf("hemograma.pdf"));
        ia.responder("```json\n{\"resumen\": \"Tu presión está algo alta.\", \"cuidados\": [\"Evita los saltos\"], "
                + "\"recomendadas\": [{\"codigo\": \"" + cardio + "\", \"motivo\": \"Es de bajo impacto.\"}, "
                + "{\"codigo\": \"no-existe\", \"motivo\": \"x\"}, {\"codigo\": \"" + saltos + "\", \"motivo\": \"x\"}, "
                + "{\"codigo\": \"" + deOtraSede + "\", \"motivo\": \"x\"}], "
                + "\"restringidas\": [{\"codigo\": \"" + saltos + "\", \"motivo\": \"El alto impacto sube tu presión.\"}]}"
                + "\n```");

        // Sin elegir objetivo en la pantalla, se usa el de su perfil
        insertar("perfiles_socio", new Document("socio_id", socioDe(CORREO)).append("objetivo", "movilidad")
                .append("altura_cm", 170).append("fecha_actualizacion", new Date()));
        MvcResult analisis = post(RECOMENDACION, "{}", acceso);
        assertThat(estado(analisis)).as(analisis.getResponse().getContentAsString()).isEqualTo(200);
        assertThat((String) leer(analisis, "$.resumen")).isEqualTo("Tu presión está algo alta.");
        assertThat((List<String>) leer(analisis, "$.cuidados")).containsExactly("Evita los saltos");
        // El catálogo es de todo el gimnasio: la de otra sede también vale
        assertThat((List<String>) leer(analisis, "$.recomendadas[*].nombre")).containsExactly("Cardio suave",
                "Remo largo");
        assertThat((List<String>) leer(analisis, "$.recomendadas[*].motivo")).containsExactly("Es de bajo impacto.",
                "x");
        assertThat(analisis.getResponse().getContentAsString()).doesNotContain("restringidas", "HIIT de saltos");
        assertThat((String) leer(analisis, "$.objetivo_texto")).isEqualTo("Movilidad");
        assertThat((Boolean) leer(analisis, "$.desactualizada")).isFalse();

        ModeloIa.Turno pedido = ia.pedidos().getFirst().conversacion().getFirst();
        assertThat(ia.pedidos().getFirst().documentos()).hasSize(1);
        assertThat(pedido.texto()).contains("Objetivo del socio: Movilidad", "Altura: 170 cm", cardio, saltos, pierna,
                "impacto alto", deOtraSede).doesNotContain("Rutina borrada");

        // Lo guardado se muestra sin volver a llamar a la IA; al subir otro PDF queda desactualizado
        MvcResult consulta = get(RECOMENDACION, acceso);
        assertThat((List<String>) leer(consulta, "$.recomendadas[*].nombre")).containsExactly("Cardio suave",
                "Remo largo");
        subir("/api/v1/resultados", acceso, pdf("perfil lipidico.pdf"));
        assertThat((Boolean) leer(get(RECOMENDACION, acceso), "$.desactualizada")).isTrue();
        assertThat(ia.pedidos()).hasSize(1);
    }

    @Test
    void losDatosDeSusResultadosLlenanSoloLoQueFaltaEnSuPerfil() throws Exception {
        subir("/api/v1/resultados", acceso, pdf("chequeo.pdf"));
        insertar("perfiles_socio", new Document("socio_id", socioDe(CORREO)).append("altura_cm", 170)
                .append("fecha_actualizacion", new Date()));
        ia.responder("{\"resumen\": \"Todo en orden.\", \"cuidados\": [], \"recomendadas\": [], "
                + "\"restringidas\": [], \"datos\": {\"peso_kg\": 68.4, \"altura_cm\": 165, "
                + "\"fecha_nacimiento\": \"1998-04-12\", \"alergias\": \"Penicilina\"}}");
        assertThat(estado(post(RECOMENDACION, "{}", acceso))).isEqualTo(200);

        MvcResult perfil = get("/api/v1/socios/yo", acceso);
        assertThat(((Number) leer(perfil, "$.peso_kg")).doubleValue()).isEqualTo(68.4);
        assertThat((Integer) leer(perfil, "$.altura_cm")).isEqualTo(170);  // la que escribió él no cambia
        assertThat((String) leer(perfil, "$.fecha_nacimiento")).isEqualTo("1998-04-12");
        assertThat((String) leer(perfil, "$.alergias")).isEqualTo("Penicilina");

        // Un dato fuera de rango no se copia: queda vacío para que lo llene él
        mongo.remove(new Query(), "perfiles_socio");
        subir("/api/v1/resultados", acceso, pdf("otro.pdf"));
        ia.responder("{\"resumen\": \"Todo en orden.\", \"datos\": {\"peso_kg\": 900, \"altura_cm\": null}}");
        assertThat(estado(post(RECOMENDACION, "{}", acceso))).isEqualTo(200);
        String otro = get("/api/v1/socios/yo", acceso).getResponse().getContentAsString();
        assertThat(otro).doesNotContain("peso_kg", "altura_cm");
    }

    @Test
    void siempreRecomiendaRutinasAunqueLaIaNoElijaNinguna() throws Exception {
        subir("/api/v1/resultados", acceso, pdf("chequeo.pdf"));
        ia.responder("{\"resumen\": \"Cuida tus rodillas.\", \"cuidados\": [], \"recomendadas\": [], "
                + "\"restringidas\": [{\"codigo\": \"" + saltos + "\", \"motivo\": \"Mucho impacto.\"}]}");
        MvcResult analisis = post(RECOMENDACION, "{\"objetivo\": \"hipertrofia\"}", acceso);
        assertThat(estado(analisis)).as(analisis.getResponse().getContentAsString()).isEqualTo(200);
        // Primero la de su objetivo y luego la de nivel más bajo; nunca la restringida
        List<String> recomendadas = leer(analisis, "$.recomendadas[*].nombre");
        assertThat(recomendadas).hasSize(2).doesNotContain("HIIT de saltos");
        assertThat(recomendadas.getFirst()).isEqualTo("Pierna pesada");
        assertThat(recomendadas.get(1)).isIn("Cardio suave", "Remo largo");
    }

    @Test
    void siLaIaNoRespondeLoPedidoNoGuardaNada() throws Exception {
        subir("/api/v1/resultados", acceso, pdf("hemograma.pdf"));
        ia.responder("No puedo ayudarte con eso.");

        assertThat(estado(post(RECOMENDACION, "{}", acceso))).isEqualTo(503);
        assertThat(mongo.count(new Query(), "recomendaciones_socio")).isZero();
    }

    @Test
    void elCatalogoDelGimnasioVieneDelPanelYMarcaLoQueDijoLaIa() throws Exception {
        completarChequeo(acceso);
        MvcResult antes = get(RUTINAS, acceso);
        assertThat(estado(antes)).isEqualTo(200);
        assertThat((Boolean) leer(antes, "$.analizada")).isFalse();
        assertThat((List<String>) leer(antes, "$.rutinas[*].codigo")).containsExactlyInAnyOrder(cardio, saltos, pierna,
                deOtraSede);
        assertThat(antes.getResponse().getContentAsString()).doesNotContain("\"estado\"");

        insertar("recomendaciones_socio", new Document("socio_id", socioDe(CORREO))
                .append("resumen", "Tu presión está alta.").append("cuidados", List.of("Evita los saltos"))
                .append("recomendadas", List.of(new Document("rutina_codigo", cardio).append("motivo", "Bajo impacto."),
                        new Document("rutina_codigo", saltos).append("motivo", "x")))
                .append("restringidas", List.of(new Document("rutina_codigo", saltos)
                        .append("motivo", "El alto impacto sube tu presión.")))
                .append("resultados", List.of()).append("objetivo", null).append("generada_en", new Date()));
        MvcResult despues = get(RUTINAS, acceso);
        assertThat((Boolean) leer(despues, "$.analizada")).isTrue();
        assertThat((List<String>) leer(despues, "$.rutinas[?(@.codigo == '" + cardio + "')].estado"))
                .containsExactly("recomendada");
        // La que restringe la IA (aunque también la recomiende) no se muestra ni se abre
        assertThat((List<String>) leer(despues, "$.rutinas[*].codigo")).containsExactlyInAnyOrder(cardio, pierna,
                deOtraSede);
        assertThat((List<String>) leer(despues, "$.rutinas[?(@.codigo == '" + pierna + "')].estado")).isEmpty();
        // Recomendó una sola: se completa con la más segura que no restringió (la de nivel más bajo)
        assertThat((List<String>) leer(despues, "$.rutinas[?(@.codigo == '" + deOtraSede + "')].estado"))
                .containsExactly("recomendada");
        assertThat(estado(get(RUTINAS + "/" + saltos, acceso))).isEqualTo(404);

        // El detalle trae sus ejercicios con la máquina; la eliminada no existe para él
        MvcResult detalle = get(RUTINAS + "/" + cardio, acceso);
        assertThat(estado(detalle)).as(detalle.getResponse().getContentAsString()).isEqualTo(200);
        assertThat((String) leer(detalle, "$.estado")).isEqualTo("recomendada");
        assertThat((String) leer(detalle, "$.motivo")).isEqualTo("Bajo impacto.");
        assertThat((String) leer(detalle, "$.ejercicios[0].nombre")).isEqualTo("Ejercicio de Cardio suave");
        assertThat((String) leer(detalle, "$.ejercicios[0].maquina")).isEqualTo("Caminadora");
        assertThat((Integer) leer(detalle, "$.ejercicios[0].series")).isEqualTo(3);
        assertThat((Integer) leer(detalle, "$.ejercicios[0].descanso_segundos")).isEqualTo(60);
        assertThat(estado(get(RUTINAS + "/" + deOtraSede, acceso))).isEqualTo(200);
        assertThat(estado(get(RUTINAS + "/no-existe", acceso))).isEqualTo(404);
    }

    @Test
    void sinLlaveAvisaQueNoEstaDisponible() throws Exception {
        completarChequeo(acceso);
        ia.deshabilitar();
        assertThat((Boolean) leer(get(RECOMENDACION, acceso), "$.disponible")).isFalse();
        assertThat(estado(post(RECOMENDACION, "{}", acceso))).isEqualTo(503);
        assertThat(estado(coach("{\"mensajes\": [{\"rol\": \"socio\", \"texto\": \"Hola\"}]}"))).isEqualTo(503);
    }

    @Test
    void elCoachUsaElModeloGratuitoQueElige() throws Exception {
        completarChequeo(acceso);
        ia.responder("Hola.");
        String pregunta = "[{\"rol\": \"socio\", \"texto\": \"Hola\"}]";
        assertThat(estado(coach("{\"mensajes\": " + pregunta + "}"))).isEqualTo(200);
        assertThat(estado(coach("{\"mensajes\": " + pregunta + ", \"modelo\": \"profundo\"}"))).isEqualTo(200);
        assertThat(estado(coach("{\"mensajes\": " + pregunta + ", \"modelo\": \"equilibrado\"}"))).isEqualTo(200);
        // Sin elegir o "rapido": el configurado (GEMINI_MODELO)
        assertThat(ia.pedidos()).extracting(IaDePrueba.Pedido::version)
                .containsExactly(null, "gemini-3.8-flash", "gemini-3.6-flash");

        MvcResult otro = coach("{\"mensajes\": " + pregunta + ", \"modelo\": \"gemini-pro\"}");
        assertThat(estado(otro)).isEqualTo(400);
        assertThat(ia.pedidos()).hasSize(3);
    }

    @Test
    void elCoachRespetaLosCuidadosDeSusResultados() throws Exception {
        completarChequeo(acceso);
        insertar("recomendaciones_socio", new Document("socio_id", socioDe(CORREO))
                .append("resumen", "Tu glucosa está alta.").append("cuidados", List.of("Evita los azúcares"))
                .append("recomendadas", List.of()).append("restringidas", List.of()).append("resultados", List.of())
                .append("objetivo", "perdida_grasa").append("generada_en", new Date()));
        insertar("perfiles_socio", new Document("socio_id", socioDe(CORREO)).append("peso_kg", 64.0)
                .append("altura_cm", 168).append("alergias", "Maní").append("fecha_actualizacion", new Date()));
        ia.responder("  Prueba con un tacu tacu de quinua y ensalada.  ");

        MvcResult respuesta = coach("{\"mensajes\": [{\"rol\": \"coach\", \"texto\": \"¡Hola! ¿Qué comemos?\"}, "
                + "{\"rol\": \"socio\", \"texto\": \"¿Qué ceno hoy?\"}]}");
        assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
        assertThat((String) leer(respuesta, "$.respuesta")).isEqualTo("Prueba con un tacu tacu de quinua y ensalada.");
        assertThat(ia.pedidos().getFirst().instrucciones()).contains("Carla", "Tu glucosa está alta.",
                "- Evita los azúcares", "Pérdida de grasa", "Peso: 64.0 kg", "IMC: 22.7",
                "Alergias o restricciones (nunca las incluyas): Maní");
        assertThat(ia.pedidos().getFirst().conversacion()).extracting(ModeloIa.Turno::texto)
                .containsExactly("¿Qué ceno hoy?");

        // Un mensaje vacío de antes (por ejemplo, un audio que no se entendió) no corta la conversación
        assertThat(estado(coach("{\"mensajes\": [{\"rol\": \"socio\", \"texto\": \"\"}, "
                + "{\"rol\": \"coach\", \"texto\": \"Repítelo, por favor.\"}, "
                + "{\"rol\": \"socio\", \"texto\": \"Tengo palta, pollo y limón\"}]}"))).isEqualTo(200);
        assertThat(ia.pedidos().get(1).conversacion()).extracting(ModeloIa.Turno::texto)
                .containsExactly("Tengo palta, pollo y limón");

        assertThat(ia.pedidos().getFirst().documentos()).isEmpty();

        assertThat(estado(coach("{\"mensajes\": []}"))).isEqualTo(400);
        assertThat(estado(coach("{\"mensajes\": [{\"rol\": \"coach\", \"texto\": \"Hola\"}]}"))).isEqualTo(400);
        assertThat(estado(coach("{\"mensajes\": [{\"rol\": \"socio\", \"texto\": \"" + "a".repeat(1001) + "\"}]}")))
                .isEqualTo(400);
        assertThat(estado(post(COACH, "{\"mensajes\": [{\"rol\": \"socio\", \"texto\": \"Hola\"}]}"))).isEqualTo(401);
    }

    @Test
    void elCoachMiraLasFotosYPdfQueAdjunta() throws Exception {
        completarChequeo(acceso);
        ia.responder("Ese plato tiene mucha fritura.");

        MvcResult respuesta = coach("{\"mensajes\": [{\"rol\": \"socio\", \"texto\": \"\"}]}",
                adjunto("plato.png", PNG), pdf("adjuntos", "dieta.pdf"));
        assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
        assertThat((String) leer(respuesta, "$.respuesta")).isEqualTo("Ese plato tiene mucha fritura.");
        assertThat(ia.pedidos().getFirst().documentos()).extracting(ModeloIa.Documento::tipo)
                .containsExactly("image/png", "application/pdf");
        assertThat(ia.pedidos().getFirst().conversacion()).extracting(ModeloIa.Turno::texto)
                .containsExactly("(Te envío estos archivos.)");

        String hola = "{\"mensajes\": [{\"rol\": \"socio\", \"texto\": \"Hola\"}]}";
        assertThat(estado(coach(hola, adjunto("notas.txt", "solo texto".getBytes(StandardCharsets.UTF_8)))))
                .isEqualTo(400);
        assertThat(estado(coach(hola, adjunto("a.png", PNG), adjunto("b.png", PNG), adjunto("c.png", PNG),
                adjunto("d.png", PNG)))).isEqualTo(400);
        byte[] pesado = Arrays.copyOf(PNG, 4 * 1024 * 1024 + 1);
        assertThat(estado(coach(hola, adjunto("pesada.png", pesado)))).isEqualTo(400);
        assertThat(ia.pedidos()).hasSize(1);
    }

    @Test
    void pasaATextoLoQueDictaParaQueLoRevise() throws Exception {
        completarChequeo(acceso);
        ia.responder("  ¿Puedo comer pan en la noche?  ");

        MvcResult respuesta = subir(TRANSCRIPCION, acceso, audio(wav(1000)));
        assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
        assertThat((String) leer(respuesta, "$.texto")).isEqualTo("¿Puedo comer pan en la noche?");
        assertThat(ia.pedidos().getFirst().instrucciones()).contains("Transcribe");
        assertThat(ia.pedidos().getFirst().documentos()).extracting(ModeloIa.Documento::tipo)
                .containsExactly("audio/wav");

        ia.responder("   ");
        assertThat(estado(subir(TRANSCRIPCION, acceso, audio(wav(1000))))).isEqualTo(400);
        ia.responder("SIN_VOZ");
        assertThat(estado(subir(TRANSCRIPCION, acceso, audio(wav(1000))))).isEqualTo(400);
        assertThat(estado(subir(TRANSCRIPCION, acceso, audio(PNG)))).isEqualTo(400);
        assertThat(estado(subir(TRANSCRIPCION, acceso, audio(wav(2 * 1024 * 1024 + 1))))).isEqualTo(400);
        assertThat(ia.pedidos()).hasSize(3);
    }

    private static MockMultipartFile audio(byte[] contenido) {
        return new MockMultipartFile("audio", "audio.wav", "audio/wav", contenido);
    }

    /** La conversación va como parte JSON del multipart, junto a los adjuntos. */
    private MvcResult coach(String conversacion, MockMultipartFile... archivos) throws Exception {
        MockMultipartFile[] partes = Arrays.copyOf(archivos, archivos.length + 1);
        partes[archivos.length] = new MockMultipartFile("conversacion", "", "application/json",
                conversacion.getBytes(StandardCharsets.UTF_8));
        return subir(COACH, acceso, partes);
    }

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 0};

    private static MockMultipartFile adjunto(String nombre, byte[] contenido) {
        return new MockMultipartFile("adjuntos", nombre, "application/octet-stream", contenido);
    }

    private static byte[] wav(int largo) {
        byte[] contenido = new byte[largo];
        System.arraycopy("RIFF".getBytes(StandardCharsets.US_ASCII), 0, contenido, 0, 4);
        System.arraycopy("WAVE".getBytes(StandardCharsets.US_ASCII), 0, contenido, 8, 4);
        return contenido;
    }

    private ObjectId socioDe(String correo) {
        return mongo.findOne(Query.query(Criteria.where("correo").is(correo)), Document.class, "socios")
                .getObjectId("_id");
    }

    private ObjectId maquina(String nombre, ObjectId categoria, ObjectId grupo, String impacto, ObjectId sede) {
        return insertar("maquinas", new Document("nombre", nombre).append("marca", "Life Fitness")
                .append("categoria_id", categoria).append("grupos_ids", List.of(grupo)).append("impacto", impacto)
                .append("sede_id", sede).append("estado", "operativa").append("foto", "").append("qr_token", nombre)
                .append("eliminada", false));
    }

    /** Devuelve el código público de la rutina. */
    private String rutina(String nombre, String objetivo, String nivel, ObjectId maquina, ObjectId sede,
                          boolean eliminada) {
        Document rutina = new Document("nombre", nombre).append("descripcion", "").append("objetivo", objetivo)
                .append("nivel", nivel).append("duracion_minutos", 40).append("sede_id", sede)
                .append("ejercicios", List.of(new Document("clave", "e1").append("nombre", "Ejercicio de " + nombre)
                        .append("maquina_id", maquina).append("series", 3).append("repeticiones", "12")
                        .append("descanso_segundos", 60)))
                .append("portada", "").append("portada_tipo", "").append("eliminada", eliminada)
                .append("fecha_creacion", new Date());
        insertar("rutinas", rutina);
        return rutina.getString("codigo");
    }

    private static MockMultipartFile pdf(String nombre) {
        return pdf("archivos", nombre);
    }

    private static MockMultipartFile pdf(String campo, String nombre) {
        byte[] contenido = new byte[2048];
        Arrays.fill(contenido, (byte) ' ');
        byte[] inicio = "%PDF-1.7\n".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(inicio, 0, contenido, 0, inicio.length);
        return new MockMultipartFile(campo, nombre, "application/pdf", contenido);
    }
}
