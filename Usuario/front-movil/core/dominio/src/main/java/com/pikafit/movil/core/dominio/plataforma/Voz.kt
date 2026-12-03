package com.pikafit.movil.core.dominio.plataforma

import kotlinx.coroutines.flow.StateFlow

/** Una voz en español del celular para leer al coach. */
data class OpcionVoz(val nombre: String, val etiqueta: String)

/**
 * Lee en voz alta las respuestas del coach con una de las mejores voces en español del celular (el socio elige entre
 * tres). leyendo es la clave del mensaje que suena.
 */
interface Voz {
    val disponible: StateFlow<Boolean>
    val leyendo: StateFlow<Int?>
    val opciones: StateFlow<List<OpcionVoz>>
    val elegida: StateFlow<String?>

    fun elegir(nombre: String)

    fun leer(texto: String, clave: Int)

    fun callar()
}
