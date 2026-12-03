package com.pikafit.movil.core.ui.componentes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Titulos

/** PIKA en blanco y FIT en amarillo, con el trazo amarillo debajo (fino a la izquierda y grueso a la derecha). */
@Composable
fun LogoPikafit(modifier: Modifier = Modifier, tamano: TextUnit = 52.sp) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.semantics { contentDescription = "PikaFit" },
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = Colores.TextoFuerte)) { append("PIKA") }
                withStyle(SpanStyle(color = Colores.Primario)) { append("FIT") }
            },
            style = Titulos.Grande.copy(fontSize = tamano, lineHeight = tamano),
        )
        val ancho = (tamano.value * 3.6f).dp
        Canvas(modifier = Modifier.width(ancho).height((tamano.value / 6f).dp)) {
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
}
