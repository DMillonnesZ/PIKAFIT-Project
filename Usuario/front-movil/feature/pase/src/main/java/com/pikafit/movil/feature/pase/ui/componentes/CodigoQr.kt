package com.pikafit.movil.feature.pase.ui.componentes

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** Margen de 4 módulos alrededor, el que piden los lectores. */
private const val MARGEN = 4
private val Claro = Color.White
private val Oscuro = Color(0xFF0A0A0A)

/** Dibuja el texto como QR (módulos negros sobre blanco, con su margen) al tamaño que tenga, como en la web. */
@Composable
fun CodigoQr(texto: String, etiqueta: String, modifier: Modifier = Modifier) {
    val matriz = remember(texto) { codificar(texto) }
    Canvas(modifier = modifier.semantics { contentDescription = etiqueta }) {
        drawRect(Claro)
        val modulos = matriz.width
        val lado = size.minDimension / (modulos + MARGEN * 2)
        for (fila in 0 until modulos) {
            for (columna in 0 until modulos) {
                if (matriz[columna, fila]) {
                    // Un poco más grande que el módulo para que no queden líneas entre ellos
                    drawRect(
                        Oscuro,
                        topLeft = Offset((columna + MARGEN) * lado, (fila + MARGEN) * lado),
                        size = Size(lado + 0.5f, lado + 0.5f),
                    )
                }
            }
        }
    }
}

private fun codificar(texto: String): BitMatrix = QRCodeWriter().encode(
    texto,
    BarcodeFormat.QR_CODE,
    0,
    0,
    mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to 0),
)
