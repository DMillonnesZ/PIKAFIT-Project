package com.pikafit.movil.core.datos.remoto.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Contratos de "Rutina de hoy" (RecomendacionResponse, CatalogoResponse y RutinaDetalleResponse del back)

@Serializable
data class RutinaResumenDto(
    val codigo: String,
    val nombre: String,
    val objetivo: String? = null,
    @SerialName("objetivo_texto") val objetivoTexto: String = "",
    @SerialName("nivel_texto") val nivelTexto: String = "",
    @SerialName("duracion_minutos") val duracionMinutos: Int = 0,
    val ejercicios: Int = 0,
    @SerialName("portada_url") val portadaUrl: String? = null,
    @SerialName("portada_tipo") val portadaTipo: String? = null,
    val estado: String? = null,
    val motivo: String? = null,
)

@Serializable
data class CatalogoRutinasDto(val analizada: Boolean = false, val rutinas: List<RutinaResumenDto> = emptyList())

@Serializable
data class EjercicioRutinaDto(
    val nombre: String,
    val maquina: String? = null,
    @SerialName("maquina_foto_url") val maquinaFotoUrl: String? = null,
    val series: Int = 0,
    val repeticiones: String = "",
    @SerialName("descanso_segundos") val descansoSegundos: Int = 0,
    @SerialName("medio_url") val medioUrl: String? = null,
    @SerialName("medio_tipo") val medioTipo: String? = null,
)

@Serializable
data class RutinaDetalleDto(
    val codigo: String,
    val nombre: String,
    val descripcion: String? = null,
    @SerialName("objetivo_texto") val objetivoTexto: String = "",
    @SerialName("nivel_texto") val nivelTexto: String = "",
    @SerialName("duracion_minutos") val duracionMinutos: Int = 0,
    @SerialName("portada_url") val portadaUrl: String? = null,
    @SerialName("portada_tipo") val portadaTipo: String? = null,
    val estado: String? = null,
    val motivo: String? = null,
    val ejercicios: List<EjercicioRutinaDto> = emptyList(),
)

@Serializable
data class RecomendacionDto(
    val disponible: Boolean = false,
    @SerialName("con_resultados") val conResultados: Boolean = false,
    val desactualizada: Boolean = false,
    val resumen: String? = null,
    val cuidados: List<String> = emptyList(),
    val objetivo: String? = null,
    val recomendadas: List<RutinaResumenDto> = emptyList(),
)

/** Sin objetivo, la IA elige: el campo no se envía. */
@Serializable
data class PeticionRecomendacion(val objetivo: String? = null)

/** El vencimiento se cuenta con "segundos" desde que llega: el reloj del celular y el del servidor pueden diferir. */
@Serializable
data class PaseDto(val qr: String, val segundos: Long = 0)
