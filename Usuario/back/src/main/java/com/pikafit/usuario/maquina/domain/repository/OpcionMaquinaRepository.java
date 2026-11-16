package com.pikafit.usuario.maquina.domain.repository;

import com.pikafit.usuario.maquina.domain.model.OpcionMaquina;
import java.util.Collection;
import java.util.List;

/** Puerto: categorías y grupos musculares del catálogo. Una opción desactivada conserva su nombre. */
public interface OpcionMaquinaRepository {

    List<OpcionMaquina> porIds(Collection<String> ids);
}
