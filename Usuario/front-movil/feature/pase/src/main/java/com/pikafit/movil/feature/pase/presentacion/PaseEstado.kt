package com.pikafit.movil.feature.pase.presentacion

import com.pikafit.movil.core.dominio.modelo.Pase

/** Mi pase: el QR vigente y los segundos que le quedan. */
data class PaseEstado(
    val pase: Pase? = null,
    val restantes: Int = 0,
    val renovando: Boolean = false,
    val error: String? = null,
) {
    val cargando: Boolean get() = pase == null || renovando

    /** Los últimos 10 segundos se ven en rojo. */
    val final: Boolean get() = pase != null && restantes <= SEGUNDOS_FINALES

    private companion object {
        const val SEGUNDOS_FINALES = 10
    }
}
