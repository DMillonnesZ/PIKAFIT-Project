package com.pikafit.usuario.comunicado.infrastructure.web.dto.response;

/** tipo: aviso, promocion, evento o mantenimiento (la app elige ícono y color); tipo_texto es lo que se muestra. */
public record ComunicadoResponse(
        String identificador,
        String titulo,
        String mensaje,
        String tipo,
        String tipoTexto,
        String fotoUrl,
        String publicadoEn,
        String fechaTexto,
        boolean paraTodasLasSedes) {
}
