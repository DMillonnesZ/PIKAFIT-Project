package com.pikafit.usuario.ia.domain.repository;

import com.pikafit.usuario.ia.domain.model.Recomendacion;
import java.util.Optional;

/** Puerto: el último análisis de cada socio (uno por socio; el nuevo reemplaza al anterior). */
public interface RecomendacionRepository {

    Optional<Recomendacion> delSocio(String socioId);

    void guardar(String socioId, Recomendacion recomendacion);
}
