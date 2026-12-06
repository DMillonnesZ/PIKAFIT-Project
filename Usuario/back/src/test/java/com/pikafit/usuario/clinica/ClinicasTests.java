package com.pikafit.usuario.clinica;

import static org.assertj.core.api.Assertions.assertThat;

import com.pikafit.usuario.PruebaIntegracion;
import com.pikafit.usuario.clinica.domain.service.Guia;
import java.util.List;
import java.util.Map;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** Clínicas cercanas por GPS o por sede, y el detalle con su guía. Distancias desde el Parque Kennedy (Miraflores). */
class ClinicasTests extends PruebaIntegracion {

    private static final String CORREO = "rosa.quispe@gmail.com";
    private static final String KENNEDY = "?latitud=-12.1211&longitud=-77.0297";

    private Document miraflores;  // 0.25 km del parque y 4.6 km de la sede
    private String acceso;

    @BeforeEach
    void preparar() throws Exception {
        ObjectId surco = sede("PikaFit Surco", -12.1450, -76.9950);
        acceso = sesionActiva(socio("Rosa", "Quispe", CORREO, surco), CORREO);
        miraflores = clinica("Clínica Miraflores", -12.1230, -77.0310);
        clinica("Clínica San Isidro", -12.0970, -77.0360);  // 2.8 km del parque · 7.0 km de la sede
        clinica("Clínica Surco", -12.1450, -76.9900);       // 5.1 km del parque · 0.5 km de la sede
        clinica("Clínica Callao", -12.0560, -77.1180);      // 12 km del parque · 16 km de la sede
        cambiarClinica(clinica("Clínica Inactiva", -12.1212, -77.0298), "activa", false);
        cambiarClinica(clinica("Clínica Eliminada", -12.1212, -77.0298), "eliminada", true);
        clinica("Clínica Sin Punto", null, null);
    }

    @Nested
    class Cercanas {

        @Test
        void conUbicacionMuestraTodasDeLaMasCercanaALaMasLejana() throws Exception {
            MvcResult respuesta = get("/api/v1/clinicas/cercanas" + KENNEDY, acceso);
            assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
            assertThat((String) leer(respuesta, "$.origen")).isEqualTo("ubicacion");
            assertThat(respuesta.getResponse().getContentAsString()).doesNotContain("radio");
            // La que no tiene punto en el mapa va al final, sin distancia
            assertThat((List<String>) leer(respuesta, "$.clinicas[*].nombre")).containsExactly(
                    "Clínica Miraflores", "Clínica San Isidro", "Clínica Surco", "Clínica Callao", "Clínica Sin Punto");
            assertThat((Map<String, ?>) leer(respuesta, "$.clinicas[4]")).doesNotContainKey("distancia_km");
            assertThat((Double) leer(respuesta, "$.clinicas[0].distancia_km")).isEqualTo(0.3);
            assertThat((String) leer(respuesta, "$.clinicas[0].distancia_texto")).isEqualTo("250 m");
            assertThat((String) leer(respuesta, "$.clinicas[1].distancia_texto")).isEqualTo("2.8 km");
            assertThat((String) leer(respuesta, "$.clinicas[0].identificador")).startsWith("clinica-miraflores-");
            assertThat((String) leer(respuesta, "$.clinicas[0].horario_resumen"))
                    .isEqualTo("Lun – Vie 08:00–18:00 · Sáb 08:00–13:00");
            assertThat((String) leer(respuesta, "$.mensaje"))
                    .isEqualTo("Clínicas afiliadas, de la más cercana a la más lejana de tu ubicación.");
        }

        @Test
        void lejosDeTodasIgualLasMuestra() throws Exception {
            MvcResult respuesta = get("/api/v1/clinicas/cercanas?latitud=-13.5&longitud=-71.9", acceso);  // Cusco
            assertThat((List<String>) leer(respuesta, "$.clinicas[*].nombre")).hasSize(5);
            assertThat((String) leer(respuesta, "$.clinicas[0].nombre")).isEqualTo("Clínica Surco");
        }

        @Test
        void sinUbicacionUsaLaSedeDelSocio() throws Exception {
            MvcResult respuesta = get("/api/v1/clinicas/cercanas", acceso);
            assertThat((String) leer(respuesta, "$.origen")).isEqualTo("sede");
            assertThat((List<String>) leer(respuesta, "$.clinicas[*].nombre"))
                    .containsExactly("Clínica Surco", "Clínica Miraflores", "Clínica San Isidro", "Clínica Callao",
                            "Clínica Sin Punto");
            assertThat((String) leer(respuesta, "$.mensaje")).contains("PikaFit Surco");
        }

        @Test
        void sinUbicacionNiPuntoDeSedeListaSinDistancia() throws Exception {
            mongo.getCollection("sedes").updateMany(new Document(),
                    new Document("$set", new Document("latitud", null).append("longitud", null)));
            MvcResult respuesta = get("/api/v1/clinicas/cercanas", acceso);
            assertThat((String) leer(respuesta, "$.origen")).isEqualTo("sin_ubicacion");
            assertThat((List<String>) leer(respuesta, "$.clinicas[*].nombre")).hasSize(5)
                    .doesNotContain("Clínica Inactiva", "Clínica Eliminada");
            assertThat((List<?>) leer(respuesta, "$.clinicas[?(@.distancia_km)]")).isEmpty();
        }

        @Test
        void sinClinicasDisponiblesLoDice() throws Exception {
            mongo.getCollection("clinicas").updateMany(new Document(),
                    new Document("$set", new Document("activa", false)));
            MvcResult respuesta = get("/api/v1/clinicas/cercanas" + KENNEDY, acceso);
            assertThat((List<?>) leer(respuesta, "$.clinicas")).isEmpty();
            assertThat((String) leer(respuesta, "$.mensaje"))
                    .isEqualTo("Aún no hay clínicas afiliadas disponibles. Consulta en tu sede.");
        }

        @Test
        void laUbicacionLlegaCompletaYEnRango() throws Exception {
            MvcResult sinLongitud = get("/api/v1/clinicas/cercanas?latitud=-12.12", acceso);
            assertThat(estado(sinLongitud)).isEqualTo(400);
            assertThat((Map<String, ?>) leer(sinLongitud, "$.errors")).containsKey("ubicacion");
            assertThat(estado(get("/api/v1/clinicas/cercanas?latitud=-95&longitud=-77", acceso))).isEqualTo(400);
            assertThat(estado(get("/api/v1/clinicas/cercanas?latitud=abc&longitud=-77", acceso))).isEqualTo(400);
        }

        @Test
        void exigeSesion() throws Exception {
            assertThat(estado(get("/api/v1/clinicas/cercanas", "token-falso"))).isEqualTo(401);
        }

        @Test
        void buscaPorNombreDistritoODireccionSinImportarTildes() throws Exception {
            cambiarClinica(miraflores, "distrito", "Jesús María");
            MvcResult porNombre =
                    get("/api/v1/clinicas/cercanas" + KENNEDY + "&buscar=  SAN   isidro ", acceso);
            assertThat((List<String>) leer(porNombre, "$.clinicas[*].nombre")).containsExactly("Clínica San Isidro");
            assertThat((String) leer(porNombre, "$.origen")).isEqualTo("ubicacion");
            MvcResult porDistrito =
                    get("/api/v1/clinicas/cercanas" + KENNEDY + "&buscar=jesús MARIA", acceso);
            assertThat((List<String>) leer(porDistrito, "$.clinicas[*].nombre")).containsExactly("Clínica Miraflores");
            MvcResult porDireccion = get("/api/v1/clinicas/cercanas?buscar=larco", acceso);
            assertThat((List<String>) leer(porDireccion, "$.clinicas[*].nombre")).hasSize(5);
            MvcResult nada = get("/api/v1/clinicas/cercanas" + KENNEDY + "&buscar=cusco", acceso);
            assertThat((List<?>) leer(nada, "$.clinicas")).isEmpty();
            assertThat((String) leer(nada, "$.mensaje")).startsWith("Ninguna clínica coincide con tu búsqueda");
        }

        @Test
        void conServicioSoloLasQueAtiendenAhora() throws Exception {
            mongo.getCollection("clinicas").updateMany(new Document(),
                    new Document("$set", new Document("horario", semanaCompleta(false))));
            cambiarClinica(miraflores, "horario", semanaCompleta(true));
            MvcResult soloAbiertas = get("/api/v1/clinicas/cercanas" + KENNEDY + "&con_servicio=true", acceso);
            assertThat((List<String>) leer(soloAbiertas, "$.clinicas[*].nombre")).containsExactly("Clínica Miraflores");
            assertThat((Boolean) leer(soloAbiertas, "$.clinicas[0].abierta_ahora")).isTrue();
            MvcResult todas = get("/api/v1/clinicas/cercanas" + KENNEDY, acceso);
            assertThat((List<String>) leer(todas, "$.clinicas[*].nombre")).hasSize(5);

            cambiarClinica(miraflores, "horario", semanaCompleta(false));
            MvcResult ninguna = get("/api/v1/clinicas/cercanas" + KENNEDY + "&con_servicio=true", acceso);
            assertThat((List<?>) leer(ninguna, "$.clinicas")).isEmpty();
            assertThat((String) leer(ninguna, "$.mensaje")).startsWith("Ninguna clínica atiende en este momento");
        }

        @Test
        void laBusquedaTieneUnLargoMaximo() throws Exception {
            MvcResult larga = get("/api/v1/clinicas/cercanas?buscar=" + "a".repeat(81), acceso);
            assertThat(estado(larga)).isEqualTo(400);
            assertThat((Map<String, ?>) leer(larga, "$.errors")).containsKey("buscar");
        }
    }

    @Nested
    class Detalle {

        private String identificador() throws Exception {
            return leer(get("/api/v1/clinicas/cercanas" + KENNEDY, acceso), "$.clinicas[0].identificador");
        }

        @Test
        void muestraHorarioGuiaYRuta() throws Exception {
            cambiarClinica(miraflores, "foto", "clinica-miraflores.webp");
            MvcResult respuesta = get("/api/v1/clinicas/" + identificador() + KENNEDY, acceso);
            assertThat(estado(respuesta)).as(respuesta.getResponse().getContentAsString()).isEqualTo(200);
            assertThat((List<String>) leer(respuesta, "$.guia"))
                    .containsExactly(Guia.PASO_QR, "Ayuno de 8 horas.", "Lleva tu DNI.");
            assertThat((List<String>) leer(respuesta, "$.horario[*].nombre")).containsExactly(
                    "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo");
            assertThat((Map<String, Object>) leer(respuesta, "$.horario[6]"))  // domingo cerrado: sin horas
                    .containsEntry("abierto", false).doesNotContainKeys("apertura", "cierre");
            assertThat((String) leer(respuesta, "$.mapa_url"))
                    .isEqualTo("https://www.google.com/maps/dir/?api=1&destination=-12.123,-77.031");
            assertThat((String) leer(respuesta, "$.foto_url"))
                    .isEqualTo("http://panel.pruebas/api/v1/archivos/clinicas/clinica-miraflores.webp");
            assertThat((String) leer(respuesta, "$.distancia_texto")).isEqualTo("250 m");
        }

        @Test
        void sinUbicacionNoTraeDistancia() throws Exception {
            MvcResult respuesta = get("/api/v1/clinicas/" + identificador(), acceso);
            assertThat(estado(respuesta)).isEqualTo(200);
            assertThat(respuesta.getResponse().getContentAsString()).doesNotContain("distancia");
        }

        @Test
        void unaClinicaDesactivadaOInexistenteNoSeMuestra() throws Exception {
            String identificador = identificador();
            cambiarClinica(miraflores, "activa", false);
            MvcResult desactivada = get("/api/v1/clinicas/" + identificador, acceso);
            assertThat(estado(desactivada)).isEqualTo(404);
            assertThat((String) leer(desactivada, "$.message"))
                    .isEqualTo("La clínica no existe o ya no está disponible.");
            assertThat(estado(get("/api/v1/clinicas/no-existe", acceso))).isEqualTo(404);
        }
    }
}
