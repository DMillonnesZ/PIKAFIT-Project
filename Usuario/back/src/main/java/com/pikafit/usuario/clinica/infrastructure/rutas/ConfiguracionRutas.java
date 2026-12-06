package com.pikafit.usuario.clinica.infrastructure.rutas;

import com.pikafit.usuario.clinica.application.port.ProveedorRutas;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Elige quién calcula las rutas: Google si hay llave (GOOGLE_RUTAS_LLAVE); si no, OSRM. */
@Configuration
@EnableConfigurationProperties(PropiedadesRutas.class)
class ConfiguracionRutas {

    private static final Logger REGISTRO = LoggerFactory.getLogger(ConfiguracionRutas.class);

    @Bean
    ProveedorRutas proveedorRutas(PropiedadesRutas propiedades, Clock reloj) {
        if (!propiedades.habilitado()) {
            REGISTRO.warn("Rutas desactivadas (RUTAS_HABILITADO=false): Cómo llegar solo ofrece Google Maps");
        } else if (propiedades.conGoogle()) {
            REGISTRO.info("Rutas de Cómo llegar: Google Routes API (auto, transporte público y a pie)");
            return new RutasGoogle(propiedades, reloj);
        } else {
            REGISTRO.info("Rutas de Cómo llegar: OSRM en {} (auto y a pie)", propiedades.urlBase());
        }
        return new RutasOsrm(propiedades, reloj);
    }
}
