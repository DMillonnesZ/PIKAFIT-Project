package com.pikafit.movil.feature.clinicas.ui.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pikafit.movil.core.ui.componentes.Boton
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.core.ui.tema.Movimiento
import com.pikafit.movil.core.ui.tema.Titulos

/** Rayo amarillo que se parte en dos: aún le falta algo del chequeo para continuar. */
@Composable
fun RayoPartido(titulo: String, mensaje: String, onCerrar: () -> Unit) {
    val separacion = remember { Animatable(0f) }
    LaunchedEffect(Unit) { separacion.animateTo(1f, tween(Movimiento.LENTA, delayMillis = 150, easing = Movimiento.CurvaSalida)) }

    Dialog(onDismissRequest = onCerrar) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.widthIn(max = 380.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth(0.6f).aspectRatio(0.8f)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val x = size.width / 100f
                    val y = size.height / 125f
                    // Mitad de arriba y mitad de abajo del rayo, separándose por el corte
                    val arriba = Path().apply {
                        moveTo(58 * x, 0f)
                        lineTo(14 * x, 66 * y)
                        lineTo(46 * x, 66 * y)
                        lineTo(52 * x, 56 * y)
                        lineTo(40 * x, 56 * y)
                        close()
                    }
                    val abajo = Path().apply {
                        moveTo(60 * x, 60 * y)
                        lineTo(86 * x, 60 * y)
                        lineTo(40 * x, 125 * y)
                        lineTo(52 * x, 72 * y)
                        lineTo(54 * x, 70 * y)
                        close()
                    }
                    val d = 8.dp.toPx() * separacion.value
                    translate(left = -d, top = -d) { drawPath(arriba, Colores.Primario) }
                    translate(left = d, top = d) { drawPath(abajo, Colores.Primario) }
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Colores.Superficie, RoundedCornerShape(Medidas.RadioLg))
                    .border(BorderStroke(1.dp, Colores.Borde), RoundedCornerShape(Medidas.RadioLg))
                    .padding(20.dp),
            ) {
                Text(titulo, style = Titulos.Mediano, color = Colores.TextoFuerte, textAlign = TextAlign.Center)
                Text(mensaje, color = Colores.TextoSuave, fontFamily = Figtree, fontSize = 15.sp, textAlign = TextAlign.Center)
                Boton(texto = "Entendido", onClick = onCerrar)
            }
        }
    }
}
