package com.pikafit.movil.feature.comunicados.presentacion

import com.pikafit.movil.core.dominio.modelo.Comunicado
import com.pikafit.movil.core.dominio.modelo.TipoComunicado

/** Un tipo presente en la lista y cuántos hay (para su filtro). */
data class TipoPresente(val tipo: TipoComunicado, val cantidad: Int)

/** Comunicados: la lista cargada, el filtro por tipo y el que llegó desde una notificación. */
data class ComunicadosEstado(
    val comunicados: List<Comunicado>? = null,
    val pagina: Int = 1,
    val hayMas: Boolean = false,
    val cargandoMas: Boolean = false,
    val error: String? = null,
    val filtro: TipoComunicado? = null,
    /** El que se abrió desde una notificación: queda abierto, destacado y a la vista. */
    val ver: String? = null,
    /** Cuándo se abrió la pantalla: para la marca "Nuevo". */
    val ahoraMs: Long = System.currentTimeMillis(),
) {
    val tiposPresentes: List<TipoPresente>
        get() = TipoComunicado.entries
            .map { tipo -> TipoPresente(tipo, comunicados.orEmpty().count { it.tipo == tipo }) }
            .filter { it.cantidad > 0 }

    val filtrados: List<Comunicado>
        get() = comunicados.orEmpty().filter { filtro == null || it.tipo == filtro }
}
