package com.pikafit.movil.core.ui.tema

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

/** Medidas compartidas (múltiplos de 4, como en la web). */
object Medidas {
    val AltoControl = 54.dp
    val RadioSm = 8.dp
    val RadioMd = 12.dp
    val RadioLg = 14.dp
    val AnchoFormulario = 440.dp
}

private val Esquema = darkColorScheme(
    primary = Colores.Primario,
    onPrimary = Colores.TextoSobrePrimario,
    background = Colores.Fondo,
    onBackground = Colores.Texto,
    surface = Colores.Superficie,
    onSurface = Colores.Texto,
    surfaceVariant = Colores.SuperficieElevada,
    onSurfaceVariant = Colores.TextoSuave,
    outline = Colores.Borde,
    error = Colores.Error,
    onError = Colores.TextoFuerte,
)

/** Tema oscuro de PikaFit: siempre oscuro, como la web (no sigue el modo del sistema ni los colores dinámicos). */
@Composable
fun PikaFitTema(contenido: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Esquema,
        typography = TipografiaPikaFit,
        shapes = Shapes(
            small = RoundedCornerShape(Medidas.RadioSm),
            medium = RoundedCornerShape(Medidas.RadioMd),
            large = RoundedCornerShape(Medidas.RadioLg),
        ),
        content = contenido,
    )
}
