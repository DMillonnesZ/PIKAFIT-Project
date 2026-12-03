package com.pikafit.movil.core.dominio.plataforma

import com.pikafit.movil.core.dominio.modelo.ArchivoLocal

/**
 * Lee los archivos que el socio eligió en el selector del sistema. Recibe sus referencias como texto (la plataforma
 * sabe qué son); así el ViewModel nunca toca un Context ni un Uri.
 */
interface LectorArchivos {
    suspend fun leer(referencias: List<String>): List<ArchivoLocal>
}
