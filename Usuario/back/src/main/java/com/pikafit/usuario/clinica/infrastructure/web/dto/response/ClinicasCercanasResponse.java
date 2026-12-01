package com.pikafit.usuario.clinica.infrastructure.web.dto.response;

import java.util.List;

/**
 * Todas las clínicas disponibles, de la más cercana a la más lejana. origen: "ubicacion" (GPS del celular), "sede" (la
 * sede del socio) o "sin_ubicacion" (sin distancias, por nombre). mensaje es el texto listo para mostrar encima de la
 * lista (o en lugar de ella si está vacía).
 */
public record ClinicasCercanasResponse(String origen, String mensaje, List<ClinicaResumenResponse> clinicas) {
}
