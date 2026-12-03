package com.pikafit.movil.core.plataforma.fotos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.pikafit.movil.core.dominio.modelo.ArchivoLocal
import com.pikafit.movil.core.dominio.plataforma.ProcesadorFotos
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject

/** Recorta la foto al centro en un cuadrado de 320 × 320 y la guarda en JPEG (unos 30 KB), como la web. */
internal class ProcesadorFotosAndroid @Inject constructor(
    @param:ApplicationContext private val contexto: Context,
) : ProcesadorFotos {

    override suspend fun reducir(referencia: String): ArchivoLocal? = withContext(Dispatchers.IO) {
        runCatching {
            val original = leer(Uri.parse(referencia)) ?: return@runCatching null
            val lado = minOf(original.width, original.height)
            val cuadrado = Bitmap.createBitmap(original, (original.width - lado) / 2, (original.height - lado) / 2, lado, lado)
            val final = Bitmap.createScaledBitmap(cuadrado, LADO, LADO, true)
            val salida = ByteArrayOutputStream()
            final.compress(Bitmap.CompressFormat.JPEG, CALIDAD, salida)
            ArchivoLocal(nombre = "foto.jpg", tipo = "image/jpeg", contenido = salida.toByteArray())
        }.getOrNull()
    }

    /** La imagen ya reducida al leerla (nunca carga los varios MB del original), derecha según su orientación. */
    private fun leer(uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val fuente = ImageDecoder.createSource(contexto.contentResolver, uri)
            return ImageDecoder.decodeBitmap(fuente) { decodificador, informacion, _ ->
                val menor = minOf(informacion.size.width, informacion.size.height)
                val escala = maxOf(1, menor / (LADO * 2))
                decodificador.setTargetSize(informacion.size.width / escala, informacion.size.height / escala)
                decodificador.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contexto.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, medidas) }
        val menor = minOf(medidas.outWidth, medidas.outHeight)
        if (menor <= 0) return null
        val opciones = BitmapFactory.Options().apply { inSampleSize = maxOf(1, menor / (LADO * 2)) }
        return contexto.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opciones) }
    }

    private companion object {
        const val LADO = 320
        const val CALIDAD = 86
    }
}
