package com.pikafit.usuario.shared.exception;

import org.springframework.http.HttpStatus;

/** Un servicio externo (Google, la IA, el envío de avisos) no respondió. Nunca se devuelven datos a medias. */
public class ServicioNoDisponibleException extends NegocioException {

    public ServicioNoDisponibleException() {
        this(Mensajes.SERVICIO_NO_DISPONIBLE);
    }

    public ServicioNoDisponibleException(String mensaje) {
        super(HttpStatus.SERVICE_UNAVAILABLE, "SERVICIO_NO_DISPONIBLE", mensaje);
    }
}
