package com.pikafit.movil.feature.resultados.ui.componentes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.tema.Figtree

/** Tipo de archivo por su nombre ("examen.pdf" → Pdf); sin extensión conocida, PDF. */
enum class TipoArchivo(val etiqueta: String, val nombre: String, val banda: Color) {
    Pdf("PDF", "PDF", Color(0xFFC5221F)),
    Word("DOC", "Word", Color(0xFF2B579A)),
    Excel("XLS", "Excel", Color(0xFF1D6F42)),
    Imagen("IMG", "Imagen", Color(0xFFC77700)),
    ;

    companion object {
        fun de(nombre: String): TipoArchivo = when (nombre.substringAfterLast('.', "").lowercase()) {
            "doc", "docx" -> Word
            "xls", "xlsx", "csv" -> Excel
            "jpg", "jpeg", "png", "webp", "heic" -> Imagen
            else -> Pdf
        }
    }
}

private val Hoja = Color.White
private val Doblez = Color(0xFFD9D9D9)

/** Logo del tipo de archivo, como en la web: una hoja con la esquina doblada y una franja de color con PDF, DOC… */
@Composable
fun LogoArchivo(tipo: TipoArchivo, tamano: Dp = 26.dp) {
    val medidor = rememberTextMeasurer()
    val estilo = TextStyle(color = Hoja, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 5.6.sp, letterSpacing = 0.2.sp)
    Canvas(modifier = Modifier.size(tamano).semantics { contentDescription = tipo.etiqueta }) {
        val unidad = size.width / VISTA
        scale(unidad, unidad, pivot = Offset.Zero) {
            // Hoja (viewBox 24 × 24 de la web)
            drawPath(
                Path().apply {
                    moveTo(6f, 1.5f)
                    lineTo(14.5f, 1.5f)
                    lineTo(19.5f, 6.5f)
                    lineTo(19.5f, 21f)
                    quadraticTo(19.5f, 22.5f, 18f, 22.5f)
                    lineTo(6f, 22.5f)
                    quadraticTo(4.5f, 22.5f, 4.5f, 21f)
                    lineTo(4.5f, 3f)
                    quadraticTo(4.5f, 1.5f, 6f, 1.5f)
                    close()
                },
                Hoja,
            )
            drawPath(
                Path().apply {
                    moveTo(14.5f, 1.5f)
                    lineTo(14.5f, 5f)
                    quadraticTo(14.5f, 6.5f, 16f, 6.5f)
                    lineTo(19.5f, 6.5f)
                    close()
                },
                Doblez,
            )
            drawRoundRect(tipo.banda, topLeft = Offset(1.5f, 11f), size = Size(16f, 7.5f), cornerRadius = CornerRadius(1.5f))
        }
        // El texto se mide en píxeles reales (fuera de la escala) y se centra en la franja
        val texto = medidor.measure(tipo.etiqueta, estilo.copy(fontSize = estilo.fontSize * (size.width / VISTA / density)))
        drawText(
            texto,
            topLeft = Offset(
                x = 9.5f * unidad - texto.size.width / 2f,
                y = 14.75f * unidad - texto.size.height / 2f,
            ),
        )
    }
}

private const val VISTA = 24f
