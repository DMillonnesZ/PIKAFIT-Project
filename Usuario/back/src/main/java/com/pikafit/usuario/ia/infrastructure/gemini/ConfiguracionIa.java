package com.pikafit.usuario.ia.infrastructure.gemini;

import com.pikafit.usuario.ia.application.port.ModeloIa;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Con GEMINI_API_KEY el Coach IA y el análisis de resultados usan Gemini; sin ella, avisan que no están disponibles. */
@Configuration
@EnableConfigurationProperties(PropiedadesIa.class)
class ConfiguracionIa {

    private static final Logger REGISTRO = LoggerFactory.getLogger(ConfiguracionIa.class);

    @Bean
    ModeloIa modeloIa(PropiedadesIa propiedades) {
        if (propiedades.llave() == null) {
            REGISTRO.info("Coach IA y análisis de resultados desactivados: falta GEMINI_API_KEY");
            return new SinIa();
        }
        REGISTRO.info("Coach IA y análisis de resultados con Gemini (modelo {})", propiedades.modelo());
        return new ClienteGemini(propiedades.llave(), propiedades.modelo());
    }
}
