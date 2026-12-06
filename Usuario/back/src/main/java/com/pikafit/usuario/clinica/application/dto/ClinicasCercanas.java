package com.pikafit.usuario.clinica.application.dto;

import java.util.List;

/** Resultado de la búsqueda: desde dónde se midió, un texto para el socio y las clínicas en orden. */
public record ClinicasCercanas(OrigenBusqueda origen, String mensaje, List<ClinicaCercana> clinicas) {
}
