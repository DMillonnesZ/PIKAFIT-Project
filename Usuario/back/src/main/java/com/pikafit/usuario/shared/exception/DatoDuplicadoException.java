package com.pikafit.usuario.shared.exception;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;

/** Un dato que debe ser único ya está registrado: el mensaje va bajo ese campo. */
public class DatoDuplicadoException extends NegocioException {

    public DatoDuplicadoException(String campo, String mensajeCampo) {
        super(HttpStatus.CONFLICT, "DATO_DUPLICADO", Mensajes.DATO_DUPLICADO, Map.of(campo, List.of(mensajeCampo)));
    }
}
