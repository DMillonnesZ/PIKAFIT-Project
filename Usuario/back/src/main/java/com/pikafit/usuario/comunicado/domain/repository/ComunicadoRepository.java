package com.pikafit.usuario.comunicado.domain.repository;

import com.pikafit.usuario.comunicado.domain.model.Comunicado;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Puerto: los comunicados que ve un socio de esa sede en ese momento (ya publicados, aún visibles, no borradores
 * ni archivados, para todas las sedes o la suya). Del más reciente al más antiguo.
 */
public interface ComunicadoRepository {

    List<Comunicado> visibles(String sedeId, Instant ahora, int salto, int limite);

    long contarVisibles(String sedeId, Instant ahora);

    Optional<Comunicado> visiblePorCodigo(String sedeId, String codigo, Instant ahora);
}
