package com.pikafit.usuario.comunicado.infrastructure.web;

import java.util.List;

/** Una página de comunicados; hay_mas indica si se puede pedir la siguiente. */
record ComunicadosResponse(int pagina, long total, boolean hayMas, List<ComunicadoResponse> comunicados) {
}
