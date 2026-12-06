package com.pikafit.usuario.inicio.application.dto;

import com.pikafit.usuario.comunicado.api.ComunicadoResumen;
import com.pikafit.usuario.membresia.api.MembresiaActual;
import com.pikafit.usuario.resultado.api.EstadoResultados;
import com.pikafit.usuario.sede.api.HorarioSede;
import java.util.List;

/** Lo que reúne la pantalla de inicio desde los demás módulos. */
public record Inicio(String saludo, MembresiaActual membresia, HorarioSede sede, EstadoResultados resultados,
                     List<ComunicadoResumen> comunicados) {
}
