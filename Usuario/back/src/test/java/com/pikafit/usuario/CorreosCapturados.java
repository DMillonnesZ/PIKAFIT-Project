package com.pikafit.usuario;

import com.pikafit.usuario.correo.api.CorreoCodigo;
import com.pikafit.usuario.correo.api.EnvioCorreo;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** En las pruebas los correos no salen: se guardan aquí para leer el código que "llegó". */
public class CorreosCapturados implements EnvioCorreo {

    private final List<CorreoCodigo> enviados = new ArrayList<>();
    private boolean fallar;

    @Override
    public synchronized void enviarCodigo(CorreoCodigo correo) {
        if (fallar) {
            throw new IllegalStateException("servidor de correo caído (simulado)");
        }
        enviados.add(correo);
    }

    public synchronized Optional<CorreoCodigo> ultimo(String destino) {
        return enviados.stream().filter(correo -> correo.destino().equals(destino)).reduce((a, b) -> b);
    }

    public synchronized List<CorreoCodigo> todos() {
        return List.copyOf(enviados);
    }

    public synchronized void simularFalla(boolean fallar) {
        this.fallar = fallar;
    }

    public synchronized void limpiar() {
        enviados.clear();
        fallar = false;
    }
}
