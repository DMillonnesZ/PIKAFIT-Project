package com.pikafit.movil.core.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas

enum class TipoAlerta { Error, Aviso, Exito }

/** Mensaje en una caja de color plano. Lo que va debajo (un enlace, un botón) entra en extra. */
@Composable
fun Alerta(
    texto: String,
    modifier: Modifier = Modifier,
    tipo: TipoAlerta = TipoAlerta.Error,
    extra: (@Composable () -> Unit)? = null,
) {
    val (fondo, borde, color) = when (tipo) {
        TipoAlerta.Error -> Triple(Colores.ErrorFondo, Colores.ErrorBorde, Colores.ErrorTexto)
        TipoAlerta.Aviso -> Triple(Colores.PrimarioSuave, Colores.PrimarioBorde, Colores.AvisoTexto)
        TipoAlerta.Exito -> Triple(Colores.ExitoFondo, Colores.ExitoBorde, Colores.Exito)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(fondo, RoundedCornerShape(Medidas.RadioMd))
            .border(BorderStroke(1.dp, borde), RoundedCornerShape(Medidas.RadioMd))
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(text = texto, color = color, fontFamily = Figtree, fontSize = 14.sp)
        extra?.invoke()
    }
}
