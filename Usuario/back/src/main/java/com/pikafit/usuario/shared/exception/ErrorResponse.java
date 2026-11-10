package com.pikafit.usuario.shared.exception;

import java.util.List;
import java.util.Map;

/**
 * Formato único de error, igual al de la API del panel:
 * {timestamp, status, error, message, path, codigo, errors}. "errors" agrupa los mensajes por campo.
 */
public record ErrorResponse(
        String timestamp,
        int status,
        String error,
        String message,
        String path,
        String codigo,
        Map<String, List<String>> errors) {
}
