package com.pikafit.movil.core.plataforma.documentos

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.pikafit.movil.core.dominio.plataforma.VisorDocumentos
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

/**
 * Guarda el documento en la caché de la app (se borra sola) y lo abre con el visor del celular por FileProvider: el
 * visor solo puede leer ese archivo y nada más.
 */
internal class VisorDocumentosAndroid @Inject constructor(
    @param:ApplicationContext private val contexto: Context,
) : VisorDocumentos {

    override suspend fun abrir(nombre: String, tipo: String, contenido: ByteArray): Boolean {
        val archivo = withContext(Dispatchers.IO) {
            val carpeta = File(contexto.cacheDir, CARPETA).apply { mkdirs() }
            // Solo letras, números y separadores: el nombre lo eligió el socio al subirlo
            val seguro = nombre.replace(Regex("[^\\p{L}\\p{N} ._-]"), "_").take(MAXIMO_NOMBRE).ifBlank { "documento.pdf" }
            File(carpeta, seguro).apply { writeBytes(contenido) }
        }
        val uri = FileProvider.getUriForFile(contexto, "${contexto.packageName}.$CARPETA", archivo)
        val intento = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, tipo)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            contexto.startActivity(intento)
            true
        } catch (sinVisor: ActivityNotFoundException) {
            false
        }
    }

    private companion object {
        const val CARPETA = "documentos"
        const val MAXIMO_NOMBRE = 120
    }
}
