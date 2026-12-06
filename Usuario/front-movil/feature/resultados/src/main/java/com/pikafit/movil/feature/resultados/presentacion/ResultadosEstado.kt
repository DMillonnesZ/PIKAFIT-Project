package com.pikafit.movil.feature.resultados.presentacion

import com.pikafit.movil.core.dominio.modelo.MisResultados

/** "Mis resultados": la lista, la subida en curso y el archivo que se está por eliminar. */
data class ResultadosEstado(
    val datos: MisResultados? = null,
    val errorCarga: String? = null,
    /** Lo que salió mal al subir, abrir o eliminar. */
    val aviso: String? = null,
    /** Porcentaje de la subida en curso (null: no está subiendo). */
    val subiendo: Int? = null,
    /** Código del archivo que pidió eliminar (espera el "Sí, eliminar"). */
    val porEliminar: String? = null,
    val eliminando: String? = null,
    val abriendo: String? = null,
) {
    val lleno: Boolean get() = datos != null && datos.archivos.size >= datos.maximoArchivos
    val puedeSubir: Boolean get() = datos != null && !lleno && subiendo == null

    /** El único archivo no se elimina: sin resultados se le cerraría su espacio. */
    val puedeEliminar: Boolean get() = (datos?.archivos?.size ?: 0) > 1

    /** Hasta cuánto puede subir, o por qué ya no. */
    val ayudaSubir: String
        get() = when {
            datos == null -> ""
            lleno -> "Ya tienes ${datos.maximoArchivos} archivos. Elimina alguno para subir otros."
            else -> "PDF de hasta ${datos.tamanoMaximoMb} MB cada uno."
        }
}
