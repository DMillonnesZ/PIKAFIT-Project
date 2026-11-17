package com.pikafit.usuario.shared.security;

import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

/**
 * Deja en "eventos_seguridad" los bloqueos temporales de un correo y los límites por IP superados, para detectar
 * ataques de fuerza bruta. La colección es del panel (estructura, validación e índice TTL de 90 días en
 * bitacora/persistencia/esquemas.py del panel); la app solo agrega documentos con origen "app". Nunca guarda
 * contraseñas, códigos ni el correo completo. Si la base falla queda en el log y la petición sigue igual.
 */
@Component
public class EventosSeguridad {

    public enum Tipo {
        BLOQUEO_CORREO_IP("bloqueo_correo_ip"),
        BLOQUEO_CORREO("bloqueo_correo"),
        LIMITE_SOLICITUDES("limite_solicitudes");

        private final String valor;

        Tipo(String valor) {
            this.valor = valor;
        }
    }

    private static final Logger SEGURIDAD = LoggerFactory.getLogger("seguridad");
    private static final String COLECCION = "eventos_seguridad";

    private final MongoTemplate mongo;
    private final Clock reloj;

    EventosSeguridad(MongoTemplate mongo, Clock reloj) {
        this.mongo = mongo;
        this.reloj = reloj;
    }

    /** Bloqueo temporal de un correo (se guarda enmascarado). */
    public void bloqueo(Tipo tipo, String ip, String correo) {
        registrar(tipo, ip, enmascarar(correo), "");
    }

    /** Límite por IP superado en una zona (inicio_sesion, verificacion, recuperacion o renovacion). */
    public void limite(String ip, String zona) {
        registrar(Tipo.LIMITE_SOLICITUDES, ip, "", zona);
    }

    /** socio@gmail.com → so***@gmail.com: permite seguir un caso sin exponer el correo. */
    public static String enmascarar(String correo) {
        if (correo == null || !correo.contains("@")) {
            return "";
        }
        String usuario = correo.substring(0, correo.indexOf('@'));
        return usuario.substring(0, Math.min(2, usuario.length())) + "***" + correo.substring(correo.indexOf('@'));
    }

    private void registrar(Tipo tipo, String ip, String correo, String zona) {
        Document evento = new Document("fecha", Date.from(Instant.now(reloj)))
                .append("origen", "app")
                .append("tipo", tipo.valor)
                .append("ip", ip)
                .append("correo", correo)
                .append("zona", zona)
                .append("id_solicitud", "");
        try {
            mongo.getCollection(COLECCION).insertOne(evento);
        } catch (DataAccessException | com.mongodb.MongoException error) {
            SEGURIDAD.error("No se pudo guardar el evento de seguridad {} (IP {}): {}", tipo.valor, ip,
                    error.getMessage());
        }
    }
}
