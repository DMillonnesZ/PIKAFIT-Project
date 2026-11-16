package com.pikafit.usuario.comunicado.application.dto;

import com.pikafit.usuario.comunicado.domain.model.Comunicado;
import java.util.List;

/** Una página de comunicados; hayMas indica si se puede pedir la siguiente. */
public record PaginaComunicados(List<Comunicado> comunicados, int pagina, long total, boolean hayMas) {
}
