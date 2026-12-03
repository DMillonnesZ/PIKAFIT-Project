package com.pikafit.movil.core.dominio.modelo

/** Un mensaje del chat con el Coach IA. */
data class MensajeCoach(
    val delSocio: Boolean,
    val texto: String,
    /** Nombres de las fotos o PDF que adjuntó (los archivos no se guardan). */
    val adjuntos: List<String> = emptyList(),
    /** Lo dictó por voz. */
    val porVoz: Boolean = false,
)

/** Los tres modelos gratuitos que puede elegir (el back acepta solo estos). */
enum class ModeloCoach(val clave: String, val nombre: String, val descripcion: String) {
    Rapido("rapido", "Rápido", "Para el día a día"),
    Equilibrado("equilibrado", "Equilibrado", "Respuestas más completas"),
    Profundo("profundo", "Profundo", "Análisis más detallado"),
    ;

    companion object {
        fun de(clave: String?): ModeloCoach = entries.firstOrNull { it.clave == clave } ?: Rapido
    }
}
