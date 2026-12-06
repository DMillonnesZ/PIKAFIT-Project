package com.pikafit.movil.feature.clinicas.presentacion

import com.pikafit.movil.core.dominio.modelo.ComoLlegar
import com.pikafit.movil.core.dominio.modelo.DetalleClinica
import com.pikafit.movil.core.dominio.modelo.OpcionRuta
import com.pikafit.movil.core.dominio.modelo.Punto

data class DetalleClinicaEstado(
    val detalle: DetalleClinica? = null,
    val error: String? = null,
    val ruta: ComoLlegar? = null,
    val problemaRuta: String? = null,
    /** Modo elegido (auto, transporte o a pie); por defecto el primero disponible. */
    val modo: String? = null,
    /** Dónde está ahora el socio: mueve el punto azul del mapa. */
    val posicion: Punto? = null,
) {
    val opcion: OpcionRuta?
        get() = ruta?.opciones?.let { opciones ->
            opciones.firstOrNull { it.modo == modo } ?: opciones.firstOrNull { it.disponible } ?: opciones.firstOrNull()
        }
}
