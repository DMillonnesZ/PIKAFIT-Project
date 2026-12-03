package com.pikafit.movil.core.ui.plataforma

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf

sealed interface LecturaQr {
    data class Leida(val texto: String) : LecturaQr
    data object Cancelada : LecturaQr
    data class Fallida(val mensaje: String) : LecturaQr
}

/**
 * Contrato del escáner de QR. Abrir la cámara es UI (necesita la pantalla), así que lo llama la pantalla y le pasa
 * al ViewModel solo el texto leído. Lo implementa core:plataforma.
 */
interface EscanerCodigo {
    suspend fun escanear(contexto: Context): LecturaQr
}

val LocalEscanerCodigo = staticCompositionLocalOf<EscanerCodigo> {
    error("Falta proveer EscanerCodigo en la raíz de la app")
}
