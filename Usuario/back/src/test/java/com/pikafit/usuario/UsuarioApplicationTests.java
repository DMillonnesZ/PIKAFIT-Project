package com.pikafit.usuario;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class UsuarioApplicationTests {

    @Test
    void laAplicacionArranca() {
        // Si alguna configuración o bean está mal, el contexto no carga y esta prueba falla
    }
}
