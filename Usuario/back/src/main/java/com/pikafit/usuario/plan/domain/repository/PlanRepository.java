package com.pikafit.usuario.plan.domain.repository;

import com.pikafit.usuario.plan.domain.model.Plan;
import java.util.List;

/** Puerto: lo que el dominio necesita leer de los planes, sin saber dónde están guardados. */
public interface PlanRepository {

    /** Los que se ofrecen: activos y no eliminados. */
    List<Plan> vigentes();
}
