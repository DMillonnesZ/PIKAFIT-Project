package com.pikafit.usuario.cuenta.application;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(PropiedadesCuenta.class)
class CuentaConfig {
}
