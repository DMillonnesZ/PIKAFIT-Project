package com.pikafit.movil.feature.rutina.presentacion

import com.pikafit.movil.core.dominio.modelo.CatalogoRutinas
import com.pikafit.movil.core.dominio.modelo.Objetivo
import com.pikafit.movil.core.dominio.modelo.Recomendacion
import com.pikafit.movil.core.dominio.modelo.RutinaResumen

/**
 * Rutina de hoy: el análisis de la IA, su objetivo elegido, las rutinas del gimnasio (con un filtro por objetivo) y la
 * rutina abierta en el detalle.
 */
data class RutinaEstado(
    val recomendacion: Recomendacion? = null,
    val catalogo: CatalogoRutinas? = null,
    /** El objetivo que pide al analizar (null: la IA elige). */
    val objetivo: Objetivo? = null,
    /** Filtro de las rutinas del gimnasio (null: todas). */
    val filtro: Objetivo? = null,
    val analizando: Boolean = false,
    val error: String? = null,
    /** Código de la rutina abierta en el detalle. */
    val abierta: String? = null,
) {
    val cargando: Boolean get() = recomendacion == null && error == null

    /** Solo los objetivos que tiene alguna rutina del gimnasio. */
    val objetivosDelCatalogo: List<Objetivo>
        get() = Objetivo.entries.filter { objetivo -> catalogo?.rutinas?.any { it.objetivo == objetivo } == true }

    /** Las del gimnasio con el filtro; primero las que le recomienda la IA. */
    val delCatalogo: List<RutinaResumen>
        get() = catalogo?.rutinas.orEmpty()
            .filter { filtro == null || it.objetivo == filtro }
            .sortedByDescending { it.recomendada }
}
