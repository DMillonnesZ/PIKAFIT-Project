package com.pikafit.usuario.cuenta;

import static org.assertj.core.api.Assertions.assertThat;

import com.pikafit.usuario.PruebaIntegracion;
import com.pikafit.usuario.correo.api.CorreoCodigo;
import com.pikafit.usuario.cuenta.application.service.SolicitudesCodigoService;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MvcResult;

/** Flujo completo de la cuenta del socio contra la API, con Mongo real y la forma de datos del panel. */
class CuentaSocioTests extends PruebaIntegracion {

    private static final String CORREO = "ana.torres@gmail.com";
    private static final String CONTRASENA = "Gimnasio-Seguro-2026";

    @Autowired
    private SolicitudesCodigoService solicitudes;

    private ObjectId socioId;

    @BeforeEach
    void registrarSocio() {
        socioId = socio("Ana", "Torres", CORREO, sede("PikaFit Miraflores"));
        solicitarCodigo(socioId, "alta");
    }

    private String codigoRecibido() {
        return correos.ultimo(CORREO).map(CorreoCodigo::codigo).orElseThrow();
    }

    private String verificar(String codigo) throws Exception {
        MvcResult respuesta = post("/api/v1/auth/activacion/verificacion",
                "{\"correo\":\"" + CORREO + "\",\"codigo\":\"" + codigo + "\"}");
        assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
        return leer(respuesta, "$.autorizacion");
    }

    /** Atiende el alta, activa la cuenta y devuelve la respuesta de la sesión. */
    private MvcResult activar() throws Exception {
        solicitudes.atenderPendientes();
        String autorizacion = verificar(codigoRecibido());
        return post("/api/v1/auth/activacion", "{\"autorizacion\":\"" + autorizacion + "\",\"contrasena\":\""
                + CONTRASENA + "\",\"acepta_terminos\":true}");
    }

    private MvcResult entrar(String contrasena) throws Exception {
        return post("/api/v1/auth/sesion", "{\"correo\":\"" + CORREO + "\",\"contrasena\":\"" + contrasena + "\"}");
    }

    private MvcResult entrarDesde(String ip, String contrasena) throws Exception {
        return postDesde(ip, "/api/v1/auth/sesion",
                "{\"correo\":\"" + CORREO + "\",\"contrasena\":\"" + contrasena + "\"}");
    }

    private Document cuenta() {
        return mongo.getCollection("cuentas_socio").find(new Document("socio_id", socioId)).first();
    }

    @Nested
    class Activacion {

        @Test
        void elAltaEnElPanelEnviaElCodigoYDejaLaCuentaPendiente() {
            assertThat(solicitudes.atenderPendientes()).isEqualTo(1);
            CorreoCodigo correo = correos.ultimo(CORREO).orElseThrow();
            assertThat(correo.tipo()).isEqualTo(CorreoCodigo.Tipo.ACTIVACION);
            assertThat(correo.codigo()).matches("\\d{6}");
            assertThat(correo.nombre()).isEqualTo("Ana");
            assertThat(cuenta().getString("estado")).isEqualTo("PENDIENTE");
            assertThat(cuenta().get("codigo", Document.class).getString("hash")).doesNotContain(correo.codigo());
            Document solicitud = mongo.getCollection("solicitudes_codigo_socio").find().first();
            assertThat(solicitud.getString("resultado")).isEqualTo("enviado");
            assertThat(solicitud.getDate("atendida_en")).isNotNull();
            assertThat(solicitudes.atenderPendientes()).isZero();  // no se atiende dos veces
        }

        @Test
        void activarCreaLaContrasenaAbreSesionYSoloPideResultados() throws Exception {
            MvcResult sesion = activar();
            assertThat(estado(sesion)).as(sesion.getResponse().getContentAsString()).isEqualTo(200);
            assertThat((String) leer(sesion, "$.token_acceso")).isNotBlank();
            assertThat((String) leer(sesion, "$.token_renovacion")).isNotBlank();
            assertThat((String) leer(sesion, "$.socio.nombres")).isEqualTo("Ana");
            // Sin resultados médicos todavía: es lo único que le falta antes de entrar al inicio
            assertThat((List<String>) leer(sesion, "$.socio.pendientes")).containsExactly("atencion", "resultados");
            Document cuenta = cuenta();
            assertThat(cuenta.getString("estado")).isEqualTo("ACTIVA");
            assertThat(cuenta.getString("contrasena_hash")).startsWith("{bcrypt}");
            assertThat(cuenta.get("terminos", Document.class).getInteger("version")).isEqualTo(1);
            assertThat(cuenta.get("codigo")).isNull();
        }

        @Test
        void exigeUnaContrasenaSeguraYAceptarLosTerminos() throws Exception {
            solicitudes.atenderPendientes();
            String autorizacion = verificar(codigoRecibido());
            MvcResult respuesta = post("/api/v1/auth/activacion",
                    "{\"autorizacion\":\"" + autorizacion + "\",\"contrasena\":\"12345678\",\"acepta_terminos\":false}");
            assertThat(estado(respuesta)).isEqualTo(400);
            assertThat((List<String>) leer(respuesta, "$.errors.contrasena")).contains(
                    "La contraseña no puede tener solo números.");
            assertThat((List<String>) leer(respuesta, "$.errors.acepta_terminos")).isNotEmpty();
            respuesta = post("/api/v1/auth/activacion",
                    "{\"autorizacion\":\"" + autorizacion + "\",\"contrasena\":\"AnaTorres2026\",\"acepta_terminos\":true}");
            assertThat((List<String>) leer(respuesta, "$.errors.contrasena")).contains(
                    "La contraseña se parece demasiado a tus datos personales.");
            assertThat(cuenta().getString("estado")).isEqualTo("PENDIENTE");
        }

        @Test
        void codigoEquivocadoCuentaIntentosYAlQuintoSeAnula() throws Exception {
            solicitudes.atenderPendientes();
            String malo = codigoRecibido().equals("000000") ? "111111" : "000000";
            MvcResult respuesta = post("/api/v1/auth/activacion/verificacion",
                    "{\"correo\":\"" + CORREO + "\",\"codigo\":\"" + malo + "\"}");
            assertThat(estado(respuesta)).isEqualTo(400);
            assertThat((String) leer(respuesta, "$.codigo")).isEqualTo("CODIGO_INVALIDO_O_VENCIDO");
            assertThat((List<String>) leer(respuesta, "$.errors.codigo")).containsExactly(
                    "El código no es correcto. Te quedan 4 intentos.");
            for (int i = 0; i < 3; i++) {
                post("/api/v1/auth/activacion/verificacion", "{\"correo\":\"" + CORREO + "\",\"codigo\":\"" + malo + "\"}");
            }
            respuesta = post("/api/v1/auth/activacion/verificacion",
                    "{\"correo\":\"" + CORREO + "\",\"codigo\":\"" + malo + "\"}");
            assertThat(estado(respuesta)).isEqualTo(429);
            assertThat((String) leer(respuesta, "$.codigo")).isEqualTo("INTENTOS_AGOTADOS");
            respuesta = post("/api/v1/auth/activacion/verificacion",
                    "{\"correo\":\"" + CORREO + "\",\"codigo\":\"" + codigoRecibido() + "\"}");
            assertThat(estado(respuesta)).isEqualTo(400);  // ni el correcto sirve ya
        }

        @Test
        void codigoVencidoPideAcercarseALaSede() throws Exception {
            solicitudes.atenderPendientes();
            mongo.getCollection("cuentas_socio").updateOne(new Document("socio_id", socioId),
                    new Document("$set", new Document("codigo.vence_en", Date.from(Instant.now().minusSeconds(60)))));
            MvcResult respuesta = post("/api/v1/auth/activacion/verificacion",
                    "{\"correo\":\"" + CORREO + "\",\"codigo\":\"" + codigoRecibido() + "\"}");
            assertThat(estado(respuesta)).isEqualTo(409);
            assertThat((String) leer(respuesta, "$.codigo")).isEqualTo("CODIGO_VENCIDO");
            assertThat((String) leer(respuesta, "$.message")).contains("Acércate a tu sede");
        }

        @Test
        void elReenvioDelPanelMandaUnCodigoNuevoYAnulaElAnterior() throws Exception {
            solicitudes.atenderPendientes();
            String primero = codigoRecibido();
            solicitarCodigo(socioId, "reenvio");
            solicitudes.atenderPendientes();
            String segundo = codigoRecibido();
            assertThat(correos.todos()).hasSize(2);
            if (!primero.equals(segundo)) {
                MvcResult respuesta = post("/api/v1/auth/activacion/verificacion",
                        "{\"correo\":\"" + CORREO + "\",\"codigo\":\"" + primero + "\"}");
                assertThat(estado(respuesta)).isEqualTo(400);
            }
            verificar(segundo);
        }

        @Test
        void unaCuentaYaActivaNoRecibeOtroCodigo() throws Exception {
            activar();
            solicitarCodigo(socioId, "reenvio");
            solicitudes.atenderPendientes();
            assertThat(correos.todos()).hasSize(1);
            Document ultima = mongo.getCollection("solicitudes_codigo_socio")
                    .find(new Document("motivo", "reenvio")).first();
            assertThat(ultima.getString("resultado")).isEqualTo("ya_activa");
        }

        @Test
        void siElCorreoFallaLaSolicitudQuedaParaReintentar() {
            correos.simularFalla(true);
            solicitudes.atenderPendientes();
            Document solicitud = mongo.getCollection("solicitudes_codigo_socio").find().first();
            assertThat(solicitud.get("atendida_en")).isNull();
            assertThat(solicitud.getDate("procesando_desde")).isNotNull();
        }
    }

    @Nested
    class Acceso {

        @Test
        void sinActivarRespondeIgualQueUnaContrasenaEquivocada() throws Exception {
            solicitudes.atenderPendientes();
            MvcResult respuesta = entrar(CONTRASENA);
            assertThat(estado(respuesta)).isEqualTo(401);  // no revela que el correo tiene una cuenta por activar
            assertThat((String) leer(respuesta, "$.codigo")).isEqualTo("CREDENCIALES_INVALIDAS");
            activar();
            assertThat(estado(entrar(CONTRASENA))).isEqualTo(200);
            respuesta = entrar("otra-clave-123");
            assertThat(estado(respuesta)).isEqualTo(401);
            assertThat((String) leer(respuesta, "$.codigo")).isEqualTo("CREDENCIALES_INVALIDAS");
        }

        @Test
        void correoNoRegistradoNoDiceSiExiste() throws Exception {
            MvcResult respuesta = post("/api/v1/auth/sesion",
                    "{\"correo\":\"nadie@gmail.com\",\"contrasena\":\"" + CONTRASENA + "\"}");
            assertThat(estado(respuesta)).isEqualTo(401);
            assertThat((String) leer(respuesta, "$.codigo")).isEqualTo("CREDENCIALES_INVALIDAS");
        }

        @Test
        void cincoFallosBloqueanAunqueLuegoAcierte() throws Exception {
            activar();
            for (int i = 0; i < 4; i++) {
                assertThat(estado(entrar("clave-equivocada-1"))).isEqualTo(401);
            }
            assertThat(estado(entrar("clave-equivocada-1"))).isEqualTo(429);
            MvcResult respuesta = entrar(CONTRASENA);
            assertThat(estado(respuesta)).isEqualTo(429);
            assertThat((String) leer(respuesta, "$.codigo")).isEqualTo("INTENTOS_AGOTADOS");
        }

        @Test
        void unCorreoNoRegistradoSeBloqueaIgual() throws Exception {
            String cuerpo = "{\"correo\":\"nadie@gmail.com\",\"contrasena\":\"" + CONTRASENA + "\"}";
            for (int i = 0; i < 4; i++) {
                assertThat(estado(post("/api/v1/auth/sesion", cuerpo))).isEqualTo(401);
            }
            assertThat((String) leer(post("/api/v1/auth/sesion", cuerpo), "$.codigo")).isEqualTo("INTENTOS_AGOTADOS");
        }

        @Test
        void elBloqueoDesdeUnaIpNoDejaAfueraAlDuenoEnOtra() throws Exception {
            activar();
            for (int i = 0; i < 5; i++) {
                entrarDesde("203.0.113.5", "clave-equivocada-1");  // alguien prueba contraseñas desde su conexión
            }
            assertThat(estado(entrarDesde("203.0.113.5", CONTRASENA))).isEqualTo(429);
            assertThat(estado(entrarDesde("198.51.100.9", CONTRASENA))).isEqualTo(200);  // el dueño, desde su casa
            Document evento = mongo.getCollection("eventos_seguridad").find().first();
            assertThat(evento.getString("origen")).isEqualTo("app");
            assertThat(evento.getString("tipo")).isEqualTo("bloqueo_correo_ip");
            assertThat(evento.getString("ip")).isEqualTo("203.0.113.5");
            assertThat(evento.getString("correo")).isEqualTo("an***@gmail.com");
        }

        @Test
        void cambiarDeIpNoEvadeElTopeDelCorreo() throws Exception {
            activar();
            for (int ip = 0; ip < 4; ip++) {
                for (int i = 0; i < 5; i++) {
                    entrarDesde("203.0.113." + ip, "clave-equivocada-1");
                }
            }
            assertThat(estado(entrarDesde("198.51.100.9", CONTRASENA))).isEqualTo(429);
            assertThat(mongo.getCollection("eventos_seguridad").countDocuments(new Document("tipo", "bloqueo_correo")))
                    .isEqualTo(1);
        }

        @Test
        void losIntentosVencenSolosEnMongo() throws Exception {
            entrar("clave-equivocada-1");
            Document intento = mongo.getCollection("intentos_acceso_socio").find(new Document("ip", "127.0.0.1"))
                    .first();
            assertThat(intento.getDate("expira")).isAfter(new Date());
            Document ttl = mongo.getCollection("intentos_acceso_socio").listIndexes().into(new java.util.ArrayList<>())
                    .stream().filter(indice -> "intento_caduca".equals(indice.getString("name"))).findFirst()
                    .orElseThrow();
            assertThat(((Number) ttl.get("expireAfterSeconds")).longValue()).isZero();
        }

        @Test
        void googleSoloConLaCuentaActivadaYSeVinculaLaPrimeraVez() throws Exception {
            solicitudes.atenderPendientes();
            String token = "{\"id_token\":\"google|sub-123|" + CORREO + "\"}";
            assertThat((String) leer(post("/api/v1/auth/sesion/google", token), "$.codigo"))
                    .isEqualTo("CUENTA_NO_ACTIVADA");
            activar();
            assertThat(estado(post("/api/v1/auth/sesion/google", token))).isEqualTo(200);
            assertThat(cuenta().getString("google_sub")).isEqualTo("sub-123");
            MvcResult otraCuenta = post("/api/v1/auth/sesion/google", "{\"id_token\":\"google|sub-999|otro@gmail.com\"}");
            assertThat(estado(otraCuenta)).isEqualTo(404);
            assertThat((String) leer(otraCuenta, "$.codigo")).isEqualTo("NO_REGISTRADO");
            MvcResult invalido = post("/api/v1/auth/sesion/google", "{\"id_token\":\"falso\"}");
            assertThat((String) leer(invalido, "$.codigo")).isEqualTo("GOOGLE_INVALIDO");
        }

        @Test
        void unSocioDesactivadoEnElPanelPierdeElAccesoAlInstante() throws Exception {
            String acceso = leer(activar(), "$.token_acceso");
            assertThat(estado(get("/api/v1/socios/yo", acceso))).isEqualTo(200);
            desactivarEnElPanel(socioId);
            MvcResult respuesta = get("/api/v1/socios/yo", acceso);
            assertThat(estado(respuesta)).isEqualTo(403);
            assertThat((String) leer(respuesta, "$.codigo")).isEqualTo("CUENTA_INACTIVA");
            assertThat((String) leer(entrar(CONTRASENA), "$.codigo")).isEqualTo("CUENTA_INACTIVA");
        }
    }

    @Nested
    class Sesiones {

        @Test
        void renovarCambiaElTokenYReusarUnoViejoCierraTodo() throws Exception {
            MvcResult sesion = activar();
            String renovacion = leer(sesion, "$.token_renovacion");
            MvcResult nueva = post("/api/v1/auth/sesion/renovacion", "{\"token_renovacion\":\"" + renovacion + "\"}");
            assertThat(estado(nueva)).isEqualTo(200);
            String siguiente = leer(nueva, "$.token_renovacion");
            assertThat(siguiente).isNotEqualTo(renovacion);
            // Alguien reusa el token viejo: se cierran todas las sesiones, también la nueva
            assertThat((String) leer(post("/api/v1/auth/sesion/renovacion",
                    "{\"token_renovacion\":\"" + renovacion + "\"}"), "$.codigo")).isEqualTo("SESION_INVALIDA");
            assertThat(estado(post("/api/v1/auth/sesion/renovacion",
                    "{\"token_renovacion\":\"" + siguiente + "\"}"))).isEqualTo(401);
        }

        @Test
        void cerrarSesionInvalidaLaRenovacion() throws Exception {
            String renovacion = leer(activar(), "$.token_renovacion");
            assertThat(estado(post("/api/v1/auth/sesion/cierre", "{\"token_renovacion\":\"" + renovacion + "\"}")))
                    .isEqualTo(204);
            assertThat(estado(post("/api/v1/auth/sesion/renovacion",
                    "{\"token_renovacion\":\"" + renovacion + "\"}"))).isEqualTo(401);
        }

        @Test
        void unaAutorizacionDeUnPasoNoSirveComoSesion() throws Exception {
            solicitudes.atenderPendientes();
            String autorizacion = verificar(codigoRecibido());
            MvcResult respuesta = get("/api/v1/socios/yo", autorizacion);
            assertThat(estado(respuesta)).isEqualTo(401);
            assertThat((String) leer(respuesta, "$.codigo")).isEqualTo("SESION_INVALIDA");
        }

        @Test
        void estadoDeLaSesionYTerminos() throws Exception {
            String acceso = leer(activar(), "$.token_acceso");
            MvcResult respuesta = get("/api/v1/sesion", acceso);
            assertThat((String) leer(respuesta, "$.correo")).isEqualTo(CORREO);
            assertThat((List<String>) leer(respuesta, "$.pendientes")).containsExactly("atencion", "resultados");
            assertThat(estado(post("/api/v1/sesion/terminos", "{\"version\":2}", acceso))).isEqualTo(400);
            assertThat(estado(post("/api/v1/sesion/terminos", "{\"version\":1}", acceso))).isEqualTo(200);
        }
    }

    @Nested
    class CambioDeContrasena {

        @Test
        void conLaActualCambiaCierraLasOtrasSesionesYSigueConectado() throws Exception {
            MvcResult primera = activar();
            String accesoViejo = leer(primera, "$.token_acceso");
            String otroDispositivo = leer(entrar(CONTRASENA), "$.token_renovacion");

            MvcResult cambio = post("/api/v1/sesion/contrasena",
                    "{\"actual\":\"" + CONTRASENA + "\",\"nueva\":\"Nueva-Clave-2027\"}", accesoViejo);
            assertThat(estado(cambio)).as(cambio.getResponse().getContentAsString()).isEqualTo(200);
            String accesoNuevo = leer(cambio, "$.token_acceso");
            assertThat(estado(get("/api/v1/socios/yo", accesoNuevo))).isEqualTo(200);
            assertThat(estado(get("/api/v1/socios/yo", accesoViejo))).isEqualTo(401);
            assertThat(estado(post("/api/v1/auth/sesion/renovacion",
                    "{\"token_renovacion\":\"" + otroDispositivo + "\"}"))).isEqualTo(401);
            assertThat(estado(entrar(CONTRASENA))).isEqualTo(401);
            assertThat(estado(entrar("Nueva-Clave-2027"))).isEqualTo(200);
        }

        @Test
        void exigeLaActualYUnaNuevaSegura() throws Exception {
            String acceso = leer(activar(), "$.token_acceso");
            MvcResult equivocada = post("/api/v1/sesion/contrasena",
                    "{\"actual\":\"No-Es-Esta-2026\",\"nueva\":\"Nueva-Clave-2027\"}", acceso);
            assertThat(estado(equivocada)).isEqualTo(400);
            assertThat((List<String>) leer(equivocada, "$.errors.actual"))
                    .containsExactly("Tu contraseña actual no es correcta.");
            MvcResult igual = post("/api/v1/sesion/contrasena",
                    "{\"actual\":\"" + CONTRASENA + "\",\"nueva\":\"" + CONTRASENA + "\"}", acceso);
            assertThat((List<String>) leer(igual, "$.errors.nueva"))
                    .containsExactly("Elige una contraseña distinta a la actual.");
            MvcResult debil = post("/api/v1/sesion/contrasena",
                    "{\"actual\":\"" + CONTRASENA + "\",\"nueva\":\"12345678\"}", acceso);
            assertThat((List<String>) leer(debil, "$.errors.nueva")).isNotEmpty();
            assertThat(estado(post("/api/v1/sesion/contrasena", "{\"actual\":\"x\",\"nueva\":\"y\"}")))
                    .isEqualTo(401);
            assertThat(estado(entrar(CONTRASENA))).isEqualTo(200);  // nada cambió
        }
    }

    @Nested
    class Recuperacion {

        @Test
        void cambiarLaContrasenaCierraLasSesionesAbiertas() throws Exception {
            String accesoViejo = leer(activar(), "$.token_acceso");
            MvcResult pedido = post("/api/v1/auth/recuperacion", "{\"correo\":\"" + CORREO + "\"}");
            assertThat(estado(pedido)).isEqualTo(202);
            CorreoCodigo correo = correos.ultimo(CORREO).orElseThrow();
            assertThat(correo.tipo()).isEqualTo(CorreoCodigo.Tipo.RECUPERACION);
            MvcResult verificado = post("/api/v1/auth/recuperacion/verificacion",
                    "{\"correo\":\"" + CORREO + "\",\"codigo\":\"" + correo.codigo() + "\"}");
            String autorizacion = leer(verificado, "$.autorizacion");
            assertThat(estado(post("/api/v1/auth/recuperacion/contrasena",
                    "{\"autorizacion\":\"" + autorizacion + "\",\"contrasena\":\"Nueva-Clave-2027\"}"))).isEqualTo(204);
            assertThat((String) leer(get("/api/v1/socios/yo", accesoViejo), "$.codigo")).isEqualTo("SESION_INVALIDA");
            assertThat(estado(entrar(CONTRASENA))).isEqualTo(401);
            assertThat(estado(entrar("Nueva-Clave-2027"))).isEqualTo(200);
            // La autorización ya se usó
            assertThat(estado(post("/api/v1/auth/recuperacion/contrasena",
                    "{\"autorizacion\":\"" + autorizacion + "\",\"contrasena\":\"Otra-Clave-2028\"}"))).isEqualTo(400);
        }

        @Test
        void restablecerLaContrasenaLevantaElBloqueo() throws Exception {
            activar();
            for (int i = 0; i < 5; i++) {
                entrar("clave-equivocada-1");
            }
            assertThat(estado(entrar(CONTRASENA))).isEqualTo(429);
            post("/api/v1/auth/recuperacion", "{\"correo\":\"" + CORREO + "\"}");
            String autorizacion = leer(post("/api/v1/auth/recuperacion/verificacion",
                    "{\"correo\":\"" + CORREO + "\",\"codigo\":\"" + correos.ultimo(CORREO).orElseThrow().codigo()
                            + "\"}"), "$.autorizacion");
            post("/api/v1/auth/recuperacion/contrasena",
                    "{\"autorizacion\":\"" + autorizacion + "\",\"contrasena\":\"Nueva-Clave-2027\"}");
            assertThat(estado(entrar("Nueva-Clave-2027"))).isEqualTo(200);
        }

        @Test
        void pedirElCodigoRespondeIgualExistaONo() throws Exception {
            MvcResult existe = post("/api/v1/auth/recuperacion", "{\"correo\":\"" + CORREO + "\"}");
            MvcResult noExiste = post("/api/v1/auth/recuperacion", "{\"correo\":\"nadie@gmail.com\"}");
            assertThat(estado(existe)).isEqualTo(estado(noExiste));
            assertThat((String) leer(existe, "$.mensaje")).isEqualTo(leer(noExiste, "$.mensaje"));
            assertThat(correos.todos()).isEmpty();  // la cuenta aún no estaba activa
        }
    }
}
