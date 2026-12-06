package com.pikafit.usuario.shared.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Tareas periódicas (por ejemplo, atender las solicitudes de código que deja el panel). */
@Configuration
@EnableScheduling
public class ProgramacionConfig {
}
