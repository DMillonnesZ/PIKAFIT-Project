package com.pikafit.movil.core.plataforma.escaner

import android.content.Context
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.pikafit.movil.core.ui.plataforma.EscanerCodigo
import com.pikafit.movil.core.ui.plataforma.LecturaQr
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume

/**
 * Escáner de QR de Google (servicios de Google Play): abre su propia pantalla de cámara, así la app no pide el
 * permiso de cámara ni guarda imágenes. Solo lee códigos QR.
 */
internal class EscanerQrGoogle @Inject constructor() : EscanerCodigo {

    override suspend fun escanear(contexto: Context): LecturaQr = suspendCancellableCoroutine { continuacion ->
        val opciones = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
        GmsBarcodeScanning.getClient(contexto, opciones).startScan()
            .addOnSuccessListener { codigo ->
                val texto = codigo.rawValue
                continuacion.resume(if (texto.isNullOrBlank()) LecturaQr.Fallida(NO_SE_LEYO) else LecturaQr.Leida(texto))
            }
            .addOnCanceledListener { continuacion.resume(LecturaQr.Cancelada) }
            .addOnFailureListener { continuacion.resume(LecturaQr.Fallida(NO_SE_LEYO)) }
    }

    private companion object {
        const val NO_SE_LEYO = "No pudimos leer el código. Acércate al QR de la recepción e inténtalo de nuevo."
    }
}
