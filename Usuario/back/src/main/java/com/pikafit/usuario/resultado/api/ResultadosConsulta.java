package com.pikafit.usuario.resultado.api;

import java.util.List;

/** Fachada pública de Resultados médicos. */
public interface ResultadosConsulta {

    EstadoResultados estado(String socioId);

    /** Códigos de sus PDF, del más reciente al más antiguo (para saber si cambiaron). */
    List<String> codigos(String socioId);

    /** Sus PDF más recientes con su contenido, sin pasar de maximoBytes entre todos (siempre al menos el último). */
    List<ResultadoPdf> recientes(String socioId, long maximoBytes);
}
