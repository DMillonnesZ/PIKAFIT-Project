package com.pikafit.usuario.shared.exception;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;

/**
 * Base de los errores del negocio. Cada uno lleva su estado HTTP, un código estable para el front y Android
 * ("NO_ENCONTRADO", "SIN_PERMISO"…), un mensaje para mostrar y, si aplica, errores por campo.
 */
public abstract class NegocioException extends RuntimeException {

    private final HttpStatus estado;
    private final String codigo;
    private final transient Map<String, List<String>> errores;

    protected NegocioException(HttpStatus estado, String codigo, String mensaje) {
        this(estado, codigo, mensaje, Map.of());
    }

    protected NegocioException(HttpStatus estado, String codigo, String mensaje, Map<String, List<String>> errores) {
        super(mensaje);
        this.estado = estado;
        this.codigo = codigo;
        this.errores = Map.copyOf(errores);
    }

    public HttpStatus getEstado() {
        return estado;
    }

    public String getCodigo() {
        return codigo;
    }

    public Map<String, List<String>> getErrores() {
        return errores;
    }
}
