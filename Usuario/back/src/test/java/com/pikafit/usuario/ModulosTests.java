package com.pikafit.usuario;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Hace cumplir la arquitectura: un módulo solo usa lo público de otro (su paquete raíz o "api"), nunca sus clases
 * internas (repositorios, entidades, servicios), y no hay dependencias circulares entre módulos.
 */
class ModulosTests {

    private final ApplicationModules modulos = ApplicationModules.of(UsuarioApplication.class);

    @Test
    void losModulosRespetanSusLimites() {
        modulos.verify();
    }
}
