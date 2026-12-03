package com.pikafit.movil.core.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.core.ui.tema.Titulos

/** El servidor no respondió (sin internet, caído): el mensaje y "Reintentar". */
@Composable
fun PantallaSinRespuesta(mensaje: String, onReintentar: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().background(Colores.Fondo).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = "Sin conexión", style = Titulos.Mediano, color = Colores.TextoFuerte)
        Text(
            text = mensaje,
            color = Colores.TextoSuave,
            fontFamily = Figtree,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = Medidas.AnchoFormulario),
        )
        Boton(texto = "Reintentar", onClick = onReintentar, modifier = Modifier.widthIn(max = 280.dp))
    }
}
