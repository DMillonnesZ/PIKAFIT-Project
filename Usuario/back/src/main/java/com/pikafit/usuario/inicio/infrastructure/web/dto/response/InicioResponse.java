package com.pikafit.usuario.inicio.infrastructure.web.dto.response;

import java.util.List;

/**
 * Todo lo que muestra la pantalla de inicio. Los estados van en código (para colores e íconos) y en texto listo.
 * membresia.estado: vigente, por_vencer, vencida o por_iniciar · resultados.estado: pendiente, vigente o vencido.
 */
public record InicioResponse(String saludo, MembresiaResponse membresia, SedeResponse sede, ResultadosResponse resultados,
                      List<ComunicadoResponse> comunicados) {

    public record MembresiaResponse(String plan, String estado, String estadoTexto, String detalle, String mensaje,
                             Integer diasRestantes) {
    }

    public record SedeResponse(String nombre, String horario, boolean abiertaAhora) {
    }

    public record ResultadosResponse(String estado, String mensaje) {
    }

    public record ComunicadoResponse(String identificador, String titulo, String tipo, String tipoTexto, String fechaTexto,
                              String fotoUrl) {
    }
}
