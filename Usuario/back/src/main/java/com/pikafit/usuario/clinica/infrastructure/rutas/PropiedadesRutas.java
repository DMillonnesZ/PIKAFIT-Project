package com.pikafit.usuario.clinica.infrastructure.rutas;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Servicio de rutas por calles (application.yml, sección app.rutas). Con la llave de Google (GOOGLE_RUTAS_LLAVE) las
 * rutas las calcula la Routes API de Google: en auto con el tráfico del momento, en transporte público y a pie. Sin
 * llave, el servidor público de OSRM de FOSSGIS (routing.openstreetmap.de): solo en auto y a pie, sin tráfico.
 *
 * @param habilitado   false: no se consulta y "Cómo llegar" ofrece solo los enlaces a Google Maps
 * @param urlBase      servidor OSRM con los perfiles routed-car y routed-foot
 * @param tiempoEspera cuánto se espera cada ruta antes de darla por no disponible
 * @param cache        cuánto se reutiliza una ruta ya calculada para el mismo punto de partida
 * @param googleLlave  llave de la Routes API de Google (vacía: OSRM)
 * @param googleUrl    servidor de la Routes API
 */
@ConfigurationProperties("app.rutas")
public record PropiedadesRutas(boolean habilitado, String urlBase, Duration tiempoEspera, Duration cache,
                               String googleLlave, String googleUrl) {

    public PropiedadesRutas {
        urlBase = urlBase == null || urlBase.isBlank() ? "https://routing.openstreetmap.de" : urlBase.strip();
        tiempoEspera = tiempoEspera == null ? Duration.ofSeconds(10) : tiempoEspera;
        cache = cache == null ? Duration.ofMinutes(10) : cache;
        googleLlave = googleLlave == null || googleLlave.isBlank() ? null : googleLlave.strip();
        googleUrl = googleUrl == null || googleUrl.isBlank() ? "https://routes.googleapis.com" : googleUrl.strip();
    }

    public boolean conGoogle() {
        return googleLlave != null;
    }
}
