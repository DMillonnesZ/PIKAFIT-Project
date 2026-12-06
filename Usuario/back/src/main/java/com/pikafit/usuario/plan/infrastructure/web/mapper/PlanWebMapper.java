package com.pikafit.usuario.plan.infrastructure.web.mapper;

import com.pikafit.usuario.plan.api.TextosPlan;
import com.pikafit.usuario.plan.application.dto.PlanOfrecido;
import com.pikafit.usuario.plan.domain.model.Plan;
import com.pikafit.usuario.plan.infrastructure.web.dto.response.PlanResponse;
import com.pikafit.usuario.shared.util.Identificadores;
import com.pikafit.usuario.shared.web.ArchivosPanel;
import org.springframework.stereotype.Component;

/** Convierte lo que devuelven los casos de uso en el JSON que recibe la app (y nada más). */
@Component
public class PlanWebMapper {

    private final ArchivosPanel archivos;

    PlanWebMapper(ArchivosPanel archivos) {
        this.archivos = archivos;
    }

    public PlanResponse respuesta(PlanOfrecido ofrecido) {
        Plan plan = ofrecido.plan();
        TextosPlan.Tipo tipo = TextosPlan.tipo(plan.getDuracion(), plan.getUnidadDuracion());
        Plan.Tarjeta tarjeta = plan.getTarjeta();
        return new PlanResponse(
                Identificadores.armar(plan.getCodigo(), plan.getNombre()),
                plan.getNombre(),
                plan.getDescripcion(),
                TextosPlan.soles(plan.getPrecio()),
                TextosPlan.periodo(plan.getDuracion(), plan.getUnidadDuracion()),
                TextosPlan.duracion(plan.getDuracion(), plan.getUnidadDuracion()),
                new PlanResponse.TipoResponse(tipo.codigo(), tipo.texto()),
                plan.getBeneficios(),
                archivos.url("planes", plan.getFoto()),
                archivos.url("planes", tarjeta.icono()),
                tarjeta.tema(),
                tarjeta.insignia(),
                tarjeta.nota(),
                ofrecido.esMiPlan());
    }
}
