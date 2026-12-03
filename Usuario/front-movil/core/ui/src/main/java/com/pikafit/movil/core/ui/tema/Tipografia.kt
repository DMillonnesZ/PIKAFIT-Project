package com.pikafit.movil.core.ui.tema

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.R

/** Figtree para el texto y Barlow Condensed (cursiva, muy gruesa) para los títulos, como en la web. */
val Figtree = FontFamily(
    Font(R.font.figtree_regular, FontWeight.Normal),
    Font(R.font.figtree_medium, FontWeight.Medium),
    Font(R.font.figtree_semibold, FontWeight.SemiBold),
    Font(R.font.figtree_bold, FontWeight.Bold),
    Font(R.font.figtree_extrabold, FontWeight.ExtraBold),
)

val BarlowCondensed = FontFamily(
    Font(R.font.barlow_condensed_extrabold_italic, FontWeight.ExtraBold, FontStyle.Italic),
    Font(R.font.barlow_condensed_black_italic, FontWeight.Black, FontStyle.Italic),
)

/** Estilos de título que no trae Material: la letra condensada de la marca. */
object Titulos {
    val Grande = TextStyle(
        fontFamily = BarlowCondensed,
        fontWeight = FontWeight.Black,
        fontStyle = FontStyle.Italic,
        fontSize = 38.sp,
        lineHeight = 40.sp,
    )
    val Mediano = Grande.copy(fontSize = 28.sp, lineHeight = 30.sp)
}

internal val TipografiaPikaFit = Typography().let { base ->
    Typography(
        displayLarge = base.displayLarge.copy(fontFamily = Figtree),
        headlineMedium = base.headlineMedium.copy(fontFamily = Figtree, fontWeight = FontWeight.ExtraBold),
        titleLarge = base.titleLarge.copy(fontFamily = Figtree, fontWeight = FontWeight.ExtraBold),
        titleMedium = base.titleMedium.copy(fontFamily = Figtree, fontWeight = FontWeight.Bold),
        bodyLarge = base.bodyLarge.copy(fontFamily = Figtree),
        bodyMedium = base.bodyMedium.copy(fontFamily = Figtree),
        bodySmall = base.bodySmall.copy(fontFamily = Figtree),
        labelLarge = base.labelLarge.copy(fontFamily = Figtree, fontWeight = FontWeight.ExtraBold),
        labelMedium = base.labelMedium.copy(fontFamily = Figtree, fontWeight = FontWeight.Bold),
        labelSmall = base.labelSmall.copy(fontFamily = Figtree, fontWeight = FontWeight.Bold),
    )
}
