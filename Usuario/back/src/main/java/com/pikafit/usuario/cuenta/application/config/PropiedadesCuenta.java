package com.pikafit.usuario.cuenta.application.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Reglas configurables de la cuenta (application.yml, sección app.cuenta). Los valores por defecto son los
 * mismos del panel: código de activación de 24 horas, de recuperación de 10 minutos, 5 intentos y bloqueo de
 * 15 minutos.
 *
 * @param intentosAcceso       fallos seguidos con un correo desde una misma IP antes de bloquearlo desde esa IP
 * @param intentosAccesoCuenta fallos con un correo sumando todas las IP antes de bloquearlo en todas
 * @param googleClientIds IDs de cliente OAuth de Google aceptados (Android y web); vacío desactiva Google
 */
@ConfigurationProperties("app.cuenta")
public record PropiedadesCuenta(
        Duration vigenciaActivacion,
        Duration vigenciaRecuperacion,
        int intentosCodigo,
        int intentosAcceso,
        int intentosAccesoCuenta,
        Duration bloqueo,
        Duration esperaReenvio,
        int versionTerminos,
        boolean atenderSolicitudes,
        Duration reintentoSolicitud,
        List<String> googleClientIds) {

    public PropiedadesCuenta {
        googleClientIds = googleClientIds == null
                ? List.of()
                : googleClientIds.stream().map(String::strip).filter(id -> !id.isEmpty()).toList();
    }
}
