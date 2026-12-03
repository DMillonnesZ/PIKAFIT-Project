package com.pikafit.usuario.ia.infrastructure.gemini;

import com.pikafit.usuario.ia.application.port.ModeloIa;
import com.pikafit.usuario.shared.exception.ServicioNoDisponibleException;
import java.util.List;

/** Sin la llave de Gemini: las pantallas con IA avisan que no están disponibles. */
class SinIa implements ModeloIa {

    @Override
    public boolean habilitado() {
        return false;
    }

    @Override
    public String generar(String version, String instrucciones, List<Turno> conversacion,
                          List<Documento> documentos, double temperatura) {
        throw new ServicioNoDisponibleException();
    }
}
