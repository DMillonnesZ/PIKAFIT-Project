package com.pikafit.usuario.shared.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Datos del contrato OpenAPI (/v3/api-docs): de aquí salen los tipos del front web y de Android. Declara que las
 * rutas piden el token de sesión en la cabecera Authorization.
 */
@Configuration
public class OpenApiConfig {

    private static final String SESION = "sesion";

    @Bean
    OpenAPI contrato() {
        return new OpenAPI()
                .info(new Info()
                        .title("PikaFit · API del socio")
                        .description("La consumen la app Android y el front web de Usuario.")
                        .version("v1"))
                .components(new Components().addSecuritySchemes(SESION, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(SESION));
    }
}
