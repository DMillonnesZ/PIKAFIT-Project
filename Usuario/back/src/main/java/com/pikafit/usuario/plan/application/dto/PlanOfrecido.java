package com.pikafit.usuario.plan.application.dto;

import com.pikafit.usuario.plan.domain.model.Plan;

/** Un plan de la lista, marcando si es el que tiene el socio. */
public record PlanOfrecido(Plan plan, boolean esMiPlan) {
}
