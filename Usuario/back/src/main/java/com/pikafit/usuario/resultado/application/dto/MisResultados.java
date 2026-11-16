package com.pikafit.usuario.resultado.application.dto;

import com.pikafit.usuario.resultado.api.EstadoResultados;
import com.pikafit.usuario.resultado.domain.model.ResultadoMedico;
import java.util.List;

/** Estado, archivos guardados y los límites para mostrarlos en la pantalla. */
public record MisResultados(EstadoResultados estado, List<ResultadoMedico> archivos, int maximoArchivos,
                            int tamanoMaximoMb) {
}
