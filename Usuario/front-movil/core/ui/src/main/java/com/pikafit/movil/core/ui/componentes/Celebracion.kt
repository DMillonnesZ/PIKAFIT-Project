package com.pikafit.movil.core.ui.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Movimiento
import com.pikafit.movil.core.ui.tema.Titulos
import kotlin.random.Random

private val CONFETI = listOf(Colores.Primario, Colores.Exito, Color(0xFF3B82F6), Colores.Error, Color.White)

private class Papel(val x: Float, val retraso: Float, val velocidad: Float, val giro: Float, val color: Color, val ancho: Float)

/**
 * Celebración a pantalla completa (atención solicitada, atención registrada…): confeti de colores planos que cae, el
 * título que entra con un salto y el detalle. Se cierra sola o al tocarla.
 */
@Composable
fun Celebracion(titulo: String, detalle: String, onTerminar: () -> Unit) {
    val terminar by rememberUpdatedState(onTerminar)
    val tiempo = remember { Animatable(0f) }
    val papeles = remember {
        List(70) {
            Papel(
                x = Random.nextFloat(),
                retraso = Random.nextFloat() * 0.35f,
                velocidad = 0.8f + Random.nextFloat() * 0.6f,
                giro = Random.nextFloat() * 720f - 360f,
                color = CONFETI[it % CONFETI.size],
                ancho = 6f + Random.nextFloat() * 6f,
            )
        }
    }
    LaunchedEffect(Unit) {
        tiempo.animateTo(1f, tween(DURACION_MS, easing = LinearEasing))
        terminar()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().background(Colores.VeloAviso).clickable { terminar() },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            papeles.forEach { papel ->
                val t = ((tiempo.value - papel.retraso) / (1f - papel.retraso)).coerceIn(0f, 1f)
                if (t <= 0f) return@forEach
                val y = -20f + t * papel.velocidad * size.height
                val x = papel.x * size.width + kotlin.math.sin(t * 12f + papel.giro) * 14f
                rotate(degrees = papel.giro * t, pivot = Offset(x, y)) {
                    drawRect(papel.color, topLeft = Offset(x, y), size = Size(papel.ancho, papel.ancho * 1.6f))
                }
            }
        }
        val entrada = (tiempo.value / 0.12f).coerceIn(0f, 1f)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .padding(24.dp)
                .graphicsLayer {
                    val escala = 0.7f + 0.3f * Movimiento.CurvaSalida.transform(entrada)
                    scaleX = escala
                    scaleY = escala
                    alpha = entrada
                },
        ) {
            Text(text = titulo, style = Titulos.Grande, color = Colores.Primario, textAlign = TextAlign.Center)
            Text(text = detalle, color = Colores.TextoFuerte, fontFamily = Figtree, fontSize = 17.sp, textAlign = TextAlign.Center)
        }
    }
}

private const val DURACION_MS = 2_600
