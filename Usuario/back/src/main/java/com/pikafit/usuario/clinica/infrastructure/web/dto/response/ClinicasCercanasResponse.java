package com.pikafit.usuario.clinica.infrastructure.web.dto.response;

import java.util.List;

/**
 * Clínicas cercanas. origen: "ubicacion" (GPS del celular), "sede" (la sede del socio) o "sin_ubicacion" (sin
 * distancias). mensaje es el texto listo para mostrar encima de la lista (o en lugar de ella si está vacía).
 */
public record ClinicasCercanasResponse(String origen, int radioKm, String mensaje, List<ClinicaResumenResponse> clinicas) {
}
