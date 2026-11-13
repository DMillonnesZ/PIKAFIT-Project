package com.pikafit.usuario.plan.infrastructure.web;

import com.pikafit.usuario.plan.api.TextosPlan;
import com.pikafit.usuario.plan.application.PlanService;
import com.pikafit.usuario.plan.application.PlanService.PlanOfrecido;
import com.pikafit.usuario.plan.domain.Plan;
import com.pikafit.usuario.shared.security.SocioAutenticado;
import com.pikafit.usuario.shared.util.Identificadores;
import com.pikafit.usuario.shared.web.ArchivosPanel;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Planes", description = "Planes de membresía que ofrece el gimnasio")
@RestController
@RequestMapping("/api/v1/planes")
class PlanController {

    private final PlanService planes;
    private final ArchivosPanel archivos;

    PlanController(PlanService planes, ArchivosPanel archivos) {
        this.planes = planes;
        this.archivos = archivos;
    }

    @Operation(summary = "Planes vigentes", description = "Del más corto al más largo; es_mi_plan marca el del socio.")
    @GetMapping
    List<PlanResponse> listar(@AuthenticationPrincipal SocioAutenticado socio) {
        return planes.listar(socio.socioId()).stream().map(this::respuesta).toList();
    }

    private PlanResponse respuesta(PlanOfrecido ofrecido) {
        Plan plan = ofrecido.plan();
        TextosPlan.Tipo tipo = TextosPlan.tipo(plan.getDuracion(), plan.getUnidadDuracion());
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
                ofrecido.esMiPlan());
    }
}
