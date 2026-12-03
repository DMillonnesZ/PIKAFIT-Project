package com.pikafit.usuario.comunicado.infrastructure.web.dto.response;

import java.util.List;

/** Comunicados para mostrar como notificación; revisado_en va como desde en la siguiente consulta. */
public record AvisosResponse(List<ComunicadoResponse> comunicados, String revisadoEn) {
}
