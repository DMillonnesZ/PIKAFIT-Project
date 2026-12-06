package com.pikafit.movil.feature.rutina.presentacion

import com.pikafit.movil.core.dominio.modelo.RutinaDetalle

/** Una rutina con sus ejercicios, o por qué no se pudo cargar. */
data class DetalleRutinaEstado(val rutina: RutinaDetalle? = null, val error: String? = null)
