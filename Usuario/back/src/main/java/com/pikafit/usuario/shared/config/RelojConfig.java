package com.pikafit.usuario.shared.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Reloj único de la aplicación en hora de Lima. Los servicios lo reciben inyectado (nunca llaman a now() directo)
 * para que "hoy" sea el mismo que en el panel y las pruebas puedan fijar la fecha.
 */
@Configuration
public class RelojConfig {

    public static final ZoneId ZONA = ZoneId.of("America/Lima");

    @Bean
    Clock reloj() {
        return Clock.system(ZONA);
    }
}
