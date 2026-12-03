package com.pikafit.movil.core.dominio.modelo

data class ArchivoResultado(
    val codigo: String,
    val nombre: String,
    val tamanoTexto: String,
    val subidoEn: String,
)

/** "Mis resultados": estado (pendiente, vigente o vencido), el mensaje listo y los PDF subidos. */
data class MisResultados(
    val estado: String,
    val mensaje: String,
    val maximoArchivos: Int,
    val tamanoMaximoMb: Int,
    val archivos: List<ArchivoResultado>,
)

/** Un archivo elegido en el celular, ya leído (la plataforma lo lee; el dominio no sabe de Uri ni de Context). */
class ArchivoLocal(val nombre: String, val tipo: String, val contenido: ByteArray)

/** Avance de una subida: la barra se mueve con Avance y termina en Lista o Fallida. */
sealed interface ProgresoSubida {
    data class Avance(val fraccion: Float) : ProgresoSubida
    data class Lista(val resultados: MisResultados) : ProgresoSubida
    data class Fallida(val mensajes: List<String>) : ProgresoSubida
}
