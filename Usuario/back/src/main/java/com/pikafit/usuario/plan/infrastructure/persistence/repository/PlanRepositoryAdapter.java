package com.pikafit.usuario.plan.infrastructure.persistence.repository;

import com.pikafit.usuario.plan.domain.model.Plan;
import com.pikafit.usuario.plan.domain.repository.PlanRepository;
import com.pikafit.usuario.plan.infrastructure.persistence.mapper.PlanDocumentMapper;
import java.util.List;
import org.springframework.stereotype.Component;

/** Adaptador: cumple el puerto PlanRepository leyendo la colección "planes" de MongoDB. */
@Component
class PlanRepositoryAdapter implements PlanRepository {

    private final PlanMongoRepository planes;

    PlanRepositoryAdapter(PlanMongoRepository planes) {
        this.planes = planes;
    }

    @Override
    public List<Plan> vigentes() {
        return planes.findByActivoTrueAndEliminadoFalse().stream().map(PlanDocumentMapper::aDominio).toList();
    }
}
