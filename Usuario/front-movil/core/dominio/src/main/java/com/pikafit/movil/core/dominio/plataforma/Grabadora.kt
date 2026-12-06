package com.pikafit.movil.core.dominio.plataforma

import kotlinx.coroutines.flow.Flow

/** Lo que pasa mientras dicta: el tiempo y la línea de puntos que sigue la voz; al terminar, el audio en WAV. */
sealed interface Grabacion {
    /** niveles: de 0 a 1, el más reciente al final. */
    data class EnCurso(val segundos: Int, val niveles: List<Float>) : Grabacion
    class Lista(val wav: ByteArray) : Grabacion
}

/**
 * Graba la voz del socio para dictarle al coach (necesita el permiso del micrófono, que pide la pantalla). Mientras se
 * recoge, graba; terminar() la cierra y entrega el audio; cancelar la recolección lo descarta.
 */
interface Grabadora {
    fun grabar(maximoSegundos: Int): Flow<Grabacion>

    fun terminar()
}
