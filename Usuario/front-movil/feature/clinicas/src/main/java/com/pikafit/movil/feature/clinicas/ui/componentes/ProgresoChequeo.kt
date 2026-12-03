package com.pikafit.movil.feature.clinicas.ui.componentes

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Movimiento

private data class Paso(val corto: String, val info: String, @param:DrawableRes val icono: Int)

private val PASOS = listOf(
    Paso("Pedir", "Elige una clínica y pide tu atención para hoy.", R.drawable.ic_calendario),
    Paso("Recepción", "Ve a la recepción de la clínica con tu DNI.", R.drawable.ic_dni),
    Paso("Escanear QR", "Escanea con la app PikaFit el QR que te muestren.", R.drawable.ic_qr),
    Paso("Resultados", "Sube en PDF los resultados que te entregó la clínica.", R.drawable.ic_subir),
)

/**
 * Avance del chequeo como una línea de pasos: los hechos en verde y el actual en amarillo. La línea llega hasta la
 * mitad del camino al paso actual; al completarlo, el círculo pasa a verde.
 *
 * @param actual paso en el que está (0 a 3); 4 cuando ya terminó todo
 */
@Composable
fun ProgresoChequeo(actual: Int, modifier: Modifier = Modifier) {
    val ultimo = PASOS.lastIndex
    val avance by animateFloatAsState(
        targetValue = if (actual > ultimo) 1f else ((actual - 0.5f).coerceAtLeast(0f) / ultimo),
        animationSpec = tween(Movimiento.LENTA, easing = Movimiento.CurvaSalida),
        label = "avance",
    )
    val descripcion = PASOS.getOrNull(actual)?.info ?: "Completaste tu chequeo general."
    Column(modifier = modifier.fillMaxWidth()) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Tu chequeo general: $descripcion" }
            .drawBehind {
                // Riel gris y, encima, el tramo avanzado en verde (de centro a centro de los círculos)
                val mitad = size.width / (PASOS.size * 2)
                val y = 18.dp.toPx()
                val desde = mitad
                val hasta = size.width - mitad
                drawLine(Colores.BordeSuave, Offset(desde, y), Offset(hasta, y), strokeWidth = 3.dp.toPx())
                drawLine(Colores.Exito, Offset(desde, y), Offset(desde + (hasta - desde) * avance, y), strokeWidth = 3.dp.toPx())
            },
    ) {
        PASOS.forEachIndexed { indice, paso ->
            val estado = when {
                indice < actual -> 0
                indice == actual -> 1
                else -> 2
            }
            val fondo by animateColorAsState(
                when (estado) {
                    0 -> Colores.Exito
                    1 -> Colores.Primario
                    else -> Colores.Superficie
                },
                label = "fondo",
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .background(fondo, CircleShape)
                        .border(BorderStroke(1.5.dp, if (estado == 2) Colores.Borde else fondo), CircleShape),
                ) {
                    Icon(
                        painter = painterResource(if (estado == 0) R.drawable.ic_check else paso.icono),
                        contentDescription = null,
                        tint = if (estado == 2) Colores.TextoTenue else Colores.TextoSobrePrimario,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = paso.corto,
                    color = when (estado) {
                        0 -> Colores.Exito
                        1 -> Colores.Primario
                        else -> Colores.TextoTenue
                    },
                    fontFamily = Figtree,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
    Text(
        text = descripcion,
        color = Colores.TextoSuave,
        fontFamily = Figtree,
        fontSize = 13.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(36.dp),
    )
    }
}
