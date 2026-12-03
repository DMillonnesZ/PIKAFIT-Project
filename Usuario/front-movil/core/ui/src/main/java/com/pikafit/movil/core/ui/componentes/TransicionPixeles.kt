package com.pikafit.movil.core.ui.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import com.pikafit.movil.core.ui.tema.Colores
import kotlinx.coroutines.delay
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.random.Random

/** Cuánto tardan en aparecer (o irse) todos los cuadros, y lo que dura cada uno al crecer. */
private const val REPARTO_MS = 650
private const val CUADRO_MS = 260
/** Pantalla tapada del todo antes de empezar a destaparse. */
private const val PAUSA_MS = 140L
private const val COLUMNAS = 9
/** Cada cuadro crece a saltos, como un pixel que se enciende (steps(4) de la web). */
private const val SALTOS = 4
/** Lleno se pasa un poco del borde para que no queden líneas entre cuadros. */
private const val LLENO = 1.04f

/**
 * Transición en pixeles, como en la web: la pantalla se tapa con cuadros amarillos que aparecen al azar y luego se
 * destapa de la misma forma. Con la pantalla tapada llama a onCubierta (el momento de cambiar lo de debajo). Mientras
 * dura, no deja tocar la página.
 */
@Composable
fun TransicionPixeles(onCubierta: () -> Unit, onTerminar: () -> Unit) {
    val cubierta by rememberUpdatedState(onCubierta)
    val terminar by rememberUpdatedState(onTerminar)
    val reloj = remember { Animatable(0f) }
    val tapando = remember { Animatable(1f) }
    val tramo = (REPARTO_MS + CUADRO_MS).toFloat()

    LaunchedEffect(Unit) {
        reloj.animateTo(tramo, tween(tramo.toInt(), easing = LinearEasing))
        delay(PAUSA_MS)
        cubierta()
        tapando.snapTo(0f)
        reloj.snapTo(0f)
        reloj.animateTo(tramo, tween(tramo.toInt(), easing = LinearEasing))
        terminar()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            // Bloquea los toques mientras dura
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            },
    ) {
        val filas = ceil(maxHeight.value / (maxWidth.value / COLUMNAS)).toInt()
        val retrasos = remember(filas) {
            List(COLUMNAS * filas) { Random.nextInt(REPARTO_MS) to Random.nextInt(REPARTO_MS) }
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val lado = size.width / COLUMNAS
            val ahora = reloj.value
            val tapar = tapando.value == 1f
            retrasos.forEachIndexed { indice, (alTapar, alDestapar) ->
                val avance = ((ahora - if (tapar) alTapar else alDestapar) / CUADRO_MS).coerceIn(0f, 1f)
                val escalon = floor(avance * SALTOS) / SALTOS
                val escala = (if (tapar) escalon else 1f - escalon) * LLENO
                if (escala <= 0f) return@forEachIndexed
                val columna = indice % COLUMNAS
                val fila = indice / COLUMNAS
                val medida = lado * escala
                drawRect(
                    color = Colores.Primario,
                    topLeft = Offset(columna * lado + (lado - medida) / 2, fila * lado + (lado - medida) / 2),
                    size = Size(medida, medida),
                )
            }
        }
    }
}
