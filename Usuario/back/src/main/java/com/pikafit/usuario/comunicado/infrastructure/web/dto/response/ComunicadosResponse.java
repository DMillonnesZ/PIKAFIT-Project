package com.pikafit.usuario.comunicado.infrastructure.web.dto.response;

import java.util.List;

/** Una página de comunicados; hay_mas indica si se puede pedir la siguiente. */
public record ComunicadosResponse(int pagina, long total, boolean hayMas, List<ComunicadoResponse> comunicados) {
}
