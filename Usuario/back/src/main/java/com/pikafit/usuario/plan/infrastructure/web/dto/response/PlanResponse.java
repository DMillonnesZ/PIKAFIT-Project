package com.pikafit.usuario.plan.infrastructure.web.dto.response;

import java.util.List;

/**
 * Un plan con sus textos listos: "S/ 139.00" / "mes", "3 meses", tipo "Trimestral", y su tarjeta: tema de color,
 * imagen de fondo (foto_url), icono, insignia ("Más popular") y nota al pie.
 */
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
        String iconoUrl,
        String tema,
        String insignia,
        String nota,
        boolean esMiPlan) {

    public record TipoResponse(String codigo, String texto) {
    }
}
