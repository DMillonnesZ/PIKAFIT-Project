package com.pikafit.usuario.comunicado.application.dto;

import com.pikafit.usuario.comunicado.domain.model.Comunicado;
import java.time.Instant;
import java.util.List;

/**
 * Comunicados nuevos para avisar en el celular o el navegador. revisadoEn es el "desde" de la siguiente consulta:
 * así cada aviso se muestra una sola vez en ese equipo.
 */
public record AvisosComunicados(List<Comunicado> comunicados, Instant revisadoEn) {
}
