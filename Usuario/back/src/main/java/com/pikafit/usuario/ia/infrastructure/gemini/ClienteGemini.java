package com.pikafit.usuario.ia.infrastructure.gemini;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.pikafit.usuario.ia.application.port.ModeloIa;
import com.pikafit.usuario.shared.exception.DemasiadasSolicitudesException;
import com.pikafit.usuario.shared.exception.ServicioNoDisponibleException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Gemini por su API REST (generateContent), con la llave de Google AI Studio. Los archivos (PDF, imágenes o audio) van
 * dentro del pedido en base64; las instrucciones, como instrucción del sistema. La llave nunca sale del servidor.
 */
class ClienteGemini implements ModeloIa {

    private static final Logger REGISTRO = LoggerFactory.getLogger(ClienteGemini.class);
    private static final String URL = "https://generativelanguage.googleapis.com/v1beta/models/{modelo}:generateContent";
    private static final Duration CONEXION = Duration.ofSeconds(10);
    /** Leer varios PDF toma su tiempo, pero la app no espera más de un minuto. */
    private static final Duration RESPUESTA = Duration.ofSeconds(55);
    private static final Duration REINTENTO = Duration.ofMillis(1500);
    static final String NO_RESPONDE = "La IA no respondió. Inténtalo de nuevo en unos minutos.";
    static final String MUCHAS_CONSULTAS = "La IA recibió muchas consultas. Inténtalo de nuevo en un minuto.";

    private final String llave;
    private final String modelo;
    private final RestClient cliente;

    ClienteGemini(String llave, String modelo) {
        this.llave = llave;
        this.modelo = modelo;
        HttpClient http = HttpClient.newBuilder().connectTimeout(CONEXION).build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
        fabrica.setReadTimeout(RESPUESTA);
        this.cliente = RestClient.builder().requestFactory(fabrica).build();
    }

    @Override
    public boolean habilitado() {
        return true;
    }

    @Override
    public String generar(String version, String instrucciones, List<Turno> conversacion,
                          List<Documento> documentos, double temperatura) {
        Map<String, Object> cuerpo = cuerpo(instrucciones, conversacion, documentos, temperatura);
        String elegido = version == null || version.isBlank() ? modelo : version;
        Respuesta respuesta;
        try {
            respuesta = consultar(elegido, cuerpo, false);
        } catch (RestClientResponseException saturado) {
            // Gemini saturado (500/503) suele pasar en segundos: se reintenta una vez
            REGISTRO.info("Gemini respondió {}; se reintenta", saturado.getStatusCode().value());
            esperar();
            respuesta = consultar(elegido, cuerpo, true);
        }
        String texto = texto(respuesta);
        if (texto.isBlank()) {
            REGISTRO.warn("Gemini no devolvió texto (bloqueado o vacío)");
            throw new ServicioNoDisponibleException(NO_RESPONDE);
        }
        return texto;
    }

    /** Un pedido a Gemini. Un error 5xx que no es del último intento se deja pasar para reintentar. */
    private Respuesta consultar(String elegido, Map<String, Object> cuerpo, boolean ultimo) {
        try {
            return cliente.post()
                    .uri(URL, elegido)
                    .header("x-goog-api-key", llave)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(cuerpo)
                    .retrieve()
                    .body(Respuesta.class);
        } catch (RestClientResponseException error) {
            if (error.getStatusCode().is5xxServerError() && !ultimo) {
                throw error;
            }
            if (error.getStatusCode().value() == 429) {
                throw new DemasiadasSolicitudesException(MUCHAS_CONSULTAS);
            }
            String detalle = error.getResponseBodyAsString();
            REGISTRO.warn("Gemini respondió {}: {}", error.getStatusCode().value(),
                    detalle.length() > 400 ? detalle.substring(0, 400) : detalle);
            throw new ServicioNoDisponibleException(NO_RESPONDE);
        } catch (RestClientException error) {
            REGISTRO.warn("No se pudo consultar a Gemini: {}", error.getMessage());
            throw new ServicioNoDisponibleException(NO_RESPONDE);
        }
    }

    private static void esperar() {
        try {
            Thread.sleep(REINTENTO);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new ServicioNoDisponibleException(NO_RESPONDE);
        }
    }

    /** Pedido de generateContent: instrucción del sistema y la conversación (con los archivos en el último turno). */
    static Map<String, Object> cuerpo(String instrucciones, List<Turno> conversacion, List<Documento> documentos,
                                      double temperatura) {
        List<Map<String, Object>> contenidos = new ArrayList<>();
        for (int indice = 0; indice < conversacion.size(); indice++) {
            Turno turno = conversacion.get(indice);
            List<Map<String, Object>> partes = new ArrayList<>();
            if (indice == conversacion.size() - 1) {
                for (Documento documento : documentos) {
                    partes.add(Map.of("inlineData", Map.of("mimeType", documento.tipo(),
                            "data", Base64.getEncoder().encodeToString(documento.contenido()))));
                }
            }
            partes.add(Map.of("text", turno.texto()));
            contenidos.add(Map.of("role", turno.delSocio() ? "user" : "model", "parts", partes));
        }
        return Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", instrucciones))),
                "contents", contenidos,
                "generationConfig", Map.of("temperature", temperatura));
    }

    /** El texto de la primera respuesta (sin las partes de razonamiento). */
    static String texto(Respuesta respuesta) {
        if (respuesta == null || respuesta.candidates() == null || respuesta.candidates().isEmpty()) {
            return "";
        }
        Contenido contenido = respuesta.candidates().getFirst().content();
        if (contenido == null || contenido.parts() == null) {
            return "";
        }
        return contenido.parts().stream()
                .filter(parte -> !Boolean.TRUE.equals(parte.thought()))
                .map(Parte::text)
                .filter(Objects::nonNull)
                .collect(Collectors.joining());
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Respuesta(List<Candidato> candidates) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Candidato(Contenido content) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Contenido(List<Parte> parts) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Parte(String text, Boolean thought) {
    }
}
