package com.pikafit.movil.feature.rutina.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree

private val Dato = TextStyle(color = Colores.TextoSuave, fontFamily = Figtree, fontWeight = FontWeight.Bold, fontSize = 12.sp)

/** Objetivo · nivel · minutos · ejercicios, en una fila que baja si no entra. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DatosRutina(objetivo: String, nivel: String, minutos: Int, ejercicios: Int, modifier: Modifier = Modifier) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier,
    ) {
        if (objetivo.isNotBlank()) Text(objetivo, style = Dato)
        if (nivel.isNotBlank()) Text(nivel, style = Dato)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(painterResource(R.drawable.ic_reloj), contentDescription = null, tint = Colores.TextoSuave, modifier = Modifier.size(13.dp))
            Text("$minutos min", style = Dato)
        }
        Text(if (ejercicios == 1) "1 ejercicio" else "$ejercicios ejercicios", style = Dato)
    }
}
