package com.pikafit.usuario.resultado.infrastructure.web.dto.response;

import java.util.List;

/**
 * Pantalla "Mis resultados". estado: "pendiente", "vigente" o "vencido". mensaje es el texto listo para mostrar.
 * Los límites sirven para avisar antes de elegir los archivos.
 */
public record MisResultadosResponse(
        String estado,
        String vigenteHasta,
        String mensaje,
        int maximoArchivos,
        int tamanoMaximoMb,
        List<ArchivoResponse> archivos) {

    public record ArchivoResponse(String codigo, String nombre, long tamanoBytes, String tamanoTexto, String subidoEn) {
    }
}
