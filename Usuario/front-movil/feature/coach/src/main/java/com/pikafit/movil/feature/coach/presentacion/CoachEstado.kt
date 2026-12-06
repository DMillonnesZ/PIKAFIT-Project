package com.pikafit.movil.feature.coach.presentacion

import com.pikafit.movil.core.dominio.modelo.ArchivoLocal
import com.pikafit.movil.core.dominio.modelo.MensajeCoach
import com.pikafit.movil.core.dominio.modelo.ModeloCoach

/** El chat con el coach: los mensajes, lo que está escribiendo o dictando y los archivos por enviar. */
data class CoachEstado(
    val mensajes: List<MensajeCoach> = emptyList(),
    val texto: String = "",
    val pendientes: List<ArchivoLocal> = emptyList(),
    val pensando: Boolean = false,
    val transcribiendo: Boolean = false,
    /** Lo que está en la caja lo dictó por voz: en el chat se marca así. */
    val porVoz: Boolean = false,
    val error: String? = null,
    val grabando: Boolean = false,
    val segundos: Int = 0,
    val niveles: List<Float> = List(PUNTOS_VOZ) { 0f },
    val modelo: ModeloCoach = ModeloCoach.Rapido,
    /** Saludo con su nombre. */
    val saludo: String = "",
    /** Iniciales del socio para su avatar. */
    val iniciales: String = "?",
) {
    val ocupado: Boolean get() = pensando || transcribiendo
    val puedeEnviar: Boolean get() = !ocupado && (texto.isNotBlank() || pendientes.isNotEmpty())

    companion object {
        const val PUNTOS_VOZ = 40
        const val LARGO_MAXIMO = 1_000
        const val MAXIMO_ADJUNTOS = 3
        const val MAXIMO_MB = 4
        const val MAXIMO_AUDIO_SEGUNDOS = 60
        /** Clave del saludo para la voz: no es ningún mensaje guardado. */
        const val CLAVE_SALUDO = -1
        val SUGERENCIAS = listOf(
            "¿Qué desayuno antes de entrenar?",
            "Ideas de almuerzo alto en proteína",
            "¿Qué ceno si quiero bajar de peso?",
        )
    }
}
