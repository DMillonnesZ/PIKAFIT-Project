package com.pikafit.movil.core.datos.remoto

import okhttp3.MediaType
import okhttp3.RequestBody
import okio.BufferedSink

/** Cuerpo de un archivo que avisa cuántos bytes ya se enviaron (para la barra de la subida). */
internal class CuerpoConAvance(
    private val contenido: ByteArray,
    private val tipo: MediaType?,
    private val alEnviar: (bytes: Int) -> Unit,
) : RequestBody() {

    override fun contentType(): MediaType? = tipo

    override fun contentLength(): Long = contenido.size.toLong()

    override fun writeTo(sink: BufferedSink) {
        var posicion = 0
        while (posicion < contenido.size) {
            val tramo = minOf(TRAMO, contenido.size - posicion)
            sink.write(contenido, posicion, tramo)
            posicion += tramo
            alEnviar(tramo)
        }
    }

    private companion object {
        const val TRAMO = 16 * 1024
    }
}
