package com.pikafit.usuario.resultado.domain.repository;

import com.pikafit.usuario.resultado.domain.model.ArchivoGuardado;
import com.pikafit.usuario.resultado.domain.model.ResultadoMedico;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;

/** Dónde se guardan los PDF. Hoy Mongo (GridFS); si mañana es S3, solo cambia la implementación. */
public interface AlmacenResultados {

    ResultadoMedico guardar(String socioId, String nombre, InputStream contenido);

    /** Del más reciente al más antiguo. */
    List<ResultadoMedico> delSocio(String socioId);

    long contar(String socioId);

    Optional<ArchivoGuardado> abrir(String socioId, String codigo);

    boolean eliminar(String socioId, String codigo);
}
