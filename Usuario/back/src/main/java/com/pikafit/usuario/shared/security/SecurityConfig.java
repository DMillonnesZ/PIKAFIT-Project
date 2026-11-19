package com.pikafit.usuario.shared.security;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * API sin estado: no hay sesión de servidor ni cookies; cada petición trae su token de acceso en la cabecera
 * Authorization. Todo exige sesión salvo la cuenta (activar, entrar, recuperar), la salud del servicio y el contrato.
 */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(PropiedadesLimites.class)
public class SecurityConfig {

    static final String[] RUTAS_PUBLICAS = {
        "/api/v1/auth/**",
        "/actuator/health",
        "/actuator/health/**",
        "/v3/api-docs",
        "/v3/api-docs/**",
        "/swagger-ui.html",
        "/swagger-ui/**",
    };

    @Bean
    SecurityFilterChain cadenaDeSeguridad(HttpSecurity http, ErroresDeSeguridad errores,
                                          ConvertidorDeSesion convertidor, LimitadorDeSolicitudes limitador,
                                          PropiedadesLimites limites, EventosSeguridad eventos,
                                          @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolutor)
            throws Exception {
        http
                // Límite por IP antes de cualquier otra cosa (no es un bean: solo vive en esta cadena)
                .addFilterBefore(new FiltroLimiteDeSolicitudes(limitador, resolutor, limites, eventos),
                        BearerTokenAuthenticationFilter.class)
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rutas -> rutas
                        .requestMatchers(RUTAS_PUBLICAS).permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(servidor -> servidor
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(convertidor))
                        .authenticationEntryPoint(errores)
                        .accessDeniedHandler(errores))
                .exceptionHandling(manejo -> manejo
                        .authenticationEntryPoint(errores)
                        .accessDeniedHandler(errores));
        return http.build();
    }
}
