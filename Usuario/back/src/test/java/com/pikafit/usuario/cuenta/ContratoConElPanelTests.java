package com.pikafit.usuario.cuenta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pikafit.usuario.PruebaIntegracion;
import java.util.Date;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Lo que la app guarda en Mongo es un contrato con el panel (socios/cuenta_app.py lee cuentas_socio). Estas pruebas
 * fijan ese formato: si alguien cambia un nombre de campo o un valor en el código, fallan antes de romper el panel.
 */
class ContratoConElPanelTests extends PruebaIntegracion {

    private static final String CORREO = "lucia.flores@gmail.com";

    @Autowired
    private PasswordEncoder contrasenas;

    @Test
    void laCuentaPendienteTieneElFormatoQueLeeElPanel() {
        ObjectId socio = socio("Lucía", "Flores", CORREO, sede("PikaFit Lince"));
        solicitarCodigo(socio, "alta");
        solicitudesPendientes();

        Document cuenta = mongo.getCollection("cuentas_socio").find(new Document("socio_id", socio)).first();
        assertThat(cuenta).isNotNull().doesNotContainKey("_class");
        assertThat(cuenta.getString("estado")).isEqualTo("PENDIENTE");
        Document codigo = cuenta.get("codigo", Document.class);
        assertThat(codigo.getString("proposito")).isEqualTo("ACTIVACION");
        assertThat(codigo.get("vence_en")).isInstanceOf(Date.class);
        assertThat(codigo.keySet()).containsExactlyInAnyOrder("proposito", "hash", "intentos", "enviado_en", "vence_en");

        Document solicitud = mongo.getCollection("solicitudes_codigo_socio").find().first();
        assertThat(solicitud.getString("resultado")).isEqualTo("enviado");
        assertThat(solicitud.get("atendida_en")).isInstanceOf(Date.class);
    }

    @Test
    void laCuentaActivaYSuSesionSeGuardanSinDatosDeJava() throws Exception {
        ObjectId socio = socio("Lucía", "Flores", CORREO, sede("PikaFit Lince"));
        sesionActiva(socio, CORREO);

        Document cuenta = mongo.getCollection("cuentas_socio").find(new Document("socio_id", socio)).first();
        assertThat(cuenta).doesNotContainKey("_class").doesNotContainKey("codigo");
        assertThat(cuenta.getString("estado")).isEqualTo("ACTIVA");
        assertThat(cuenta.get("activada_en")).isInstanceOf(Date.class);
        assertThat(cuenta.get("terminos", Document.class).keySet()).containsExactlyInAnyOrder("version", "aceptados_en");
        Document sesion = mongo.getCollection("sesiones_socio").find(new Document("cuenta_id", cuenta.get("_id"))).first();
        assertThat(sesion).isNotNull().doesNotContainKey("_class").containsKeys("token_hash", "expira_en");
    }

    @Test
    void laBaseRechazaUnaCuentaFueraDelContrato() {
        Document invalida = new Document("socio_id", new ObjectId()).append("correo", CORREO)
                .append("estado", "activa")  // el panel espera "ACTIVA"
                .append("version_sesion", 0).append("intentos_fallidos", 0)
                .append("fecha_creacion", new Date()).append("fecha_actualizacion", new Date());
        assertThatThrownBy(() -> mongo.insert(invalida, "cuentas_socio"))
                .hasMessageContaining("Document failed validation");
    }

    @Test
    void unaCuentaGuardadaAntesDeLaReestructuracionSeSigueLeyendo() throws Exception {
        ObjectId socio = socio("Lucía", "Flores", CORREO, sede("PikaFit Lince"));
        Date hace = new Date(System.currentTimeMillis() - 86_400_000L);
        mongo.insert(new Document("socio_id", socio).append("correo", CORREO).append("estado", "ACTIVA")
                .append("contrasena_hash", contrasenas.encode("Gimnasio-Seguro-2026"))
                .append("terminos", new Document("version", 1).append("aceptados_en", hace))
                .append("version_sesion", 0).append("intentos_fallidos", 0).append("activada_en", hace)
                .append("fecha_creacion", hace).append("fecha_actualizacion", hace).append("revision", 3L)
                // Así quedaban los documentos antes: con el nombre de una clase Java que ya no existe
                .append("_class", "com.pikafit.usuario.cuenta.domain.CuentaSocio"), "cuentas_socio");

        MvcResult respuesta = post("/api/v1/auth/sesion",
                "{\"correo\":\"" + CORREO + "\",\"contrasena\":\"Gimnasio-Seguro-2026\"}");
        assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
        assertThat((String) leer(respuesta, "$.token_acceso")).isNotBlank();
    }
}
