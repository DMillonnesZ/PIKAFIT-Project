package com.pikafit.usuario.clinica.application.dto;

import java.util.List;

/** Resultado de la búsqueda: desde dónde se buscó, el radio usado, un texto para el socio y las clínicas. */
public record ClinicasCercanas(OrigenBusqueda origen, int radioKm, String mensaje, List<ClinicaCercana> clinicas) {
}
