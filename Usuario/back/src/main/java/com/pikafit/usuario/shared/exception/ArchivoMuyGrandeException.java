package com.pikafit.usuario.shared.exception;

import org.springframework.http.HttpStatus;

/** El archivo supera el tamaño permitido. */
public class ArchivoMuyGrandeException extends NegocioException {

    public ArchivoMuyGrandeException() {
        this(Mensajes.ARCHIVO_MUY_GRANDE);
    }

    public ArchivoMuyGrandeException(String mensaje) {
        super(HttpStatus.PAYLOAD_TOO_LARGE, "ARCHIVO_MUY_GRANDE", mensaje);
    }
}
