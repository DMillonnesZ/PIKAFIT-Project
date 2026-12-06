package com.pikafit.usuario.shared.exception;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;

/** Reglas que no se pueden expresar con anotaciones (por ejemplo, que un archivo sea un PDF de verdad). */
public class DatosInvalidosException extends NegocioException {

    public DatosInvalidosException(String campo, String mensajeCampo) {
        this(Map.of(campo, List.of(mensajeCampo)));
    }

    public DatosInvalidosException(Map<String, List<String>> errores) {
        super(HttpStatus.BAD_REQUEST, "DATOS_INVALIDOS", Mensajes.DATOS_INVALIDOS, errores);
    }
}
