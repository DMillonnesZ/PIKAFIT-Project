package com.pikafit.usuario.plan.domain;

import java.util.List;
import org.bson.types.ObjectId;
import org.springframework.data.repository.Repository;

/** Solo lectura: no hereda save ni delete, así la app no puede modificar los planes del panel. */
public interface PlanRepository extends Repository<Plan, ObjectId> {

    /** Los que se ofrecen: activos y no eliminados. */
    List<Plan> findByActivoTrueAndEliminadoFalse();
}
