package com.pikafit.movil.core.ui.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Tiembla de lado a lado cada vez que cambia la señal (un número que el ViewModel sube al fallar), como el formulario
 * de la web cuando algo está mal.
 */
@Composable
fun Modifier.sacudir(senal: Int): Modifier {
    val desplazamiento = remember { Animatable(0f) }
    LaunchedEffect(senal) {
        if (senal == 0) return@LaunchedEffect
        desplazamiento.animateTo(
            targetValue = 0f,
            animationSpec = keyframes {
                durationMillis = 360
                -14f at 60
                12f at 120
                -8f at 180
                6f at 240
                -3f at 300
            },
        )
    }
    return this.graphicsLayer { translationX = desplazamiento.value }
}
