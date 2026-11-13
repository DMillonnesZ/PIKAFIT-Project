package com.pikafit.usuario.plan.application;

import com.pikafit.usuario.plan.api.TextosPlan;
import com.pikafit.usuario.plan.domain.Plan;
import com.pikafit.usuario.plan.domain.PlanRepository;
import com.pikafit.usuario.socio.api.PlanDelSocio;
import com.pikafit.usuario.socio.api.SocioConsulta;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

/** Planes vigentes, del más corto al más largo, marcando el que tiene el socio. */
@Service
public class PlanService {

    private final PlanRepository planes;
    private final SocioConsulta socios;

    PlanService(PlanRepository planes, SocioConsulta socios) {
        this.planes = planes;
        this.socios = socios;
    }

    public List<PlanOfrecido> listar(String socioId) {
        String miPlan = socios.plan(socioId).map(PlanDelSocio::planId).orElse(null);
        return planes.findByActivoTrueAndEliminadoFalse().stream()
                .sorted(Comparator.comparingInt((Plan plan) -> TextosPlan.diasAproximados(plan.getDuracion(),
                                plan.getUnidadDuracion()))
                        .thenComparing(Plan::getPrecio, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(plan -> new PlanOfrecido(plan, plan.getId().toHexString().equals(miPlan)))
                .toList();
    }

    public record PlanOfrecido(Plan plan, boolean esMiPlan) {
    }
}
