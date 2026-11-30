package com.pikafit.usuario.clinica.infrastructure.rutas;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Servicio de rutas por calles (application.yml, sección app.rutas). Por defecto el servidor público de OSRM de
 * FOSSGIS (routing.openstreetmap.de), que no pide llave: calcula en auto y a pie con los mapas de OpenStreetMap.
 *
 * @param habilitado   false: no se consulta y "Cómo llegar" ofrece solo los enlaces a Google Maps
 * @param urlBase      servidor OSRM con los perfiles routed-car y routed-foot
 * @param tiempoEspera cuánto se espera cada ruta antes de darla por no disponible
 * @param cache        cuánto se reutiliza una ruta ya calculada para el mismo punto de partida
 */
@ConfigurationProperties("app.rutas")
public record PropiedadesRutas(boolean habilitado, String urlBase, Duration tiempoEspera, Duration cache) {

    public PropiedadesRutas {
        urlBase = urlBase == null || urlBase.isBlank() ? "https://routing.openstreetmap.de" : urlBase.strip();
        tiempoEspera = tiempoEspera == null ? Duration.ofSeconds(10) : tiempoEspera;
        cache = cache == null ? Duration.ofMinutes(10) : cache;
    }
}
