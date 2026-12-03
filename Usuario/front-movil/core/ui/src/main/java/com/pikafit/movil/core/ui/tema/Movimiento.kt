package com.pikafit.movil.core.ui.tema

import androidx.compose.animation.core.CubicBezierEasing

/** Curvas y tiempos de la web (tokens.css): todas las animaciones de la app salen de aquí. */
object Movimiento {
    /** cubic-bezier(0.2, 0.8, 0.2, 1): arranca rápido y se asienta suave. */
    val CurvaSalida = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

    const val RAPIDA = 150
    const val MEDIA = 300
    const val PAGINA = 380
    const val LENTA = 600
}
