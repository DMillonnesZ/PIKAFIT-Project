package com.pikafit.movil.core.ui.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Movimiento
import com.pikafit.movil.core.ui.tema.Titulos

/**
 * PIKA en blanco y FIT en amarillo, con el trazo amarillo debajo, igual que la web: las letras caen una tras otra,
 * FIT parpadea como un letrero que se enciende y el trazo se dibuja de izquierda a derecha. Colores planos.
 */
@Composable
fun LogoPikafit(modifier: Modifier = Modifier, tamano: TextUnit = 52.sp, animado: Boolean = true) {
    val estilo = Titulos.Grande.copy(fontSize = tamano, lineHeight = tamano)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.clearAndSetSemantics { contentDescription = "PikaFit" },
    ) {
        Row {
            "PIKA".forEachIndexed { posicion, letra ->
                LetraQueCae(letra.toString(), estilo, Colores.TextoFuerte, retrasoMs = posicion * 60, animado)
            }
            Neon("FIT", estilo, retrasoMs = 380, animado)
        }
        Trazo(ancho = (tamano.value * 3.6f), alto = (tamano.value / 6f), animado = animado)
    }
}

/** Cae desde arriba con un giro leve, rebota 3 dp y se asienta (520 ms). */
@Composable
private fun LetraQueCae(letra: String, estilo: TextStyle, color: Color, retrasoMs: Int, animado: Boolean) {
    val avance = remember { Animatable(if (animado) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animado) avance.animateTo(1f, tween(520, delayMillis = retrasoMs, easing = Movimiento.CurvaSalida))
    }
    Text(
        text = letra,
        style = estilo,
        color = color,
        modifier = Modifier.graphicsLayer {
            val t = avance.value
            if (t < 0.7f) {
                val f = t / 0.7f
                alpha = f
                translationY = (-18f + 21f * f).dp.toPx()
                rotationZ = -6f + 6f * f
            } else {
                alpha = 1f
                translationY = (3f - 3f * (t - 0.7f) / 0.3f).dp.toPx()
                rotationZ = 0f
            }
        },
    )
}

/** Se enciende con dos parpadeos, como un letrero de neón (1,4 s), sin brillo alrededor. */
@Composable
private fun Neon(texto: String, estilo: TextStyle, retrasoMs: Int, animado: Boolean) {
    val opacidad = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        if (!animado) return@LaunchedEffect
        opacidad.animateTo(
            targetValue = 1f,
            animationSpec = keyframes {
                durationMillis = 1400
                delayMillis = retrasoMs
                1f at 252
                0.35f at 280
                1f at 308
                1f at 868
                0.35f at 882
                1f at 896
            },
        )
    }
    Text(text = texto, style = estilo, color = Colores.Primario, modifier = Modifier.graphicsLayer { alpha = opacidad.value })
}

/** Trazo amarillo: fino a la izquierda y grueso a la derecha; se dibuja desde la izquierda (500 ms tras 650 ms). */
@Composable
private fun Trazo(ancho: Float, alto: Float, animado: Boolean) {
    val avance = remember { Animatable(if (animado) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animado) avance.animateTo(1f, tween(500, delayMillis = 650, easing = Movimiento.CurvaSalida))
    }
    Canvas(
        modifier = Modifier
            .width(ancho.dp)
            .height(alto.dp)
            .graphicsLayer {
                transformOrigin = TransformOrigin(0f, 0.5f)
                scaleX = avance.value
                alpha = avance.value
            },
    ) {
        // Mismo trazo que el SVG de la web (viewBox 200 x 14)
        val x = size.width / 200f
        val y = size.height / 14f
        val trazo = Path().apply {
            moveTo(4 * x, 11 * y)
            cubicTo(60 * x, 10.5f * y, 130 * x, 8 * y, 198 * x, 2 * y)
            lineTo(196 * x, 8 * y)
            cubicTo(130 * x, 12 * y, 60 * x, 13 * y, 4 * x, 11 * y)
            close()
        }
        drawPath(trazo, Colores.Primario)
    }
}
