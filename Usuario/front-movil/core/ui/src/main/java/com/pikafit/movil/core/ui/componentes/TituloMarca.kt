package com.pikafit.movil.core.ui.componentes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Titulos

/** Título de pantalla como en la web: en mayúsculas, cursiva gruesa y una línea amarilla inclinada antes. */
@Composable
fun TituloMarca(texto: String, modifier: Modifier = Modifier, estilo: TextStyle = Titulos.Grande) {
    val alto = with(LocalDensity.current) { (estilo.fontSize * 0.85f).toDp() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.semantics { heading() },
    ) {
        Canvas(modifier = Modifier.size(width = 8.dp, height = alto)) {
            // Barra de 5 dp inclinada 14° (skewX), como el ::before del título de la web
            val ancho = 5.dp.toPx()
            val desvio = size.height * 0.25f
            val trazo = Path().apply {
                moveTo(desvio, 0f)
                lineTo(desvio + ancho, 0f)
                lineTo(ancho, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(trazo, Colores.Primario)
        }
        Text(texto.uppercase(), style = estilo, color = Colores.TextoFuerte)
    }
}
