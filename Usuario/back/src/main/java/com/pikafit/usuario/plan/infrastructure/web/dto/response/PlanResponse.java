package com.pikafit.usuario.plan.infrastructure.web.dto.response;

import java.util.List;

/** Un plan con sus textos listos: "S/ 139.00" / "mes", "3 meses", tipo "Trimestral". */
public record PlanResponse(
        String identificador,
        String nombre,
        String descripcion,
        String precioTexto,
        String periodo,
        String duracionTexto,
        TipoResponse tipo,
        List<String> beneficios,
        String fotoUrl,
        boolean esMiPlan) {

    public record TipoResponse(String codigo, String texto) {
    }
}
