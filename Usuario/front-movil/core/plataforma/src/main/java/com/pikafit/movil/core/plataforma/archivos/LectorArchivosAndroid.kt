package com.pikafit.movil.core.plataforma.archivos

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.pikafit.movil.core.dominio.modelo.ArchivoLocal
import com.pikafit.movil.core.dominio.plataforma.LectorArchivos
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Lee los archivos elegidos en el selector del sistema (referencias content://) fuera del hilo principal. */
internal class LectorArchivosAndroid @Inject constructor(
    @ApplicationContext private val contexto: Context,
) : LectorArchivos {

    override suspend fun leer(referencias: List<String>): List<ArchivoLocal> = withContext(Dispatchers.IO) {
        referencias.mapNotNull { referencia ->
            val uri = Uri.parse(referencia)
            val contenido = contexto.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@mapNotNull null
            ArchivoLocal(
                nombre = nombreDe(uri) ?: "resultado.pdf",
                tipo = contexto.contentResolver.getType(uri) ?: "application/pdf",
                contenido = contenido,
            )
        }
    }

    private fun nombreDe(uri: Uri): String? =
        contexto.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
}
