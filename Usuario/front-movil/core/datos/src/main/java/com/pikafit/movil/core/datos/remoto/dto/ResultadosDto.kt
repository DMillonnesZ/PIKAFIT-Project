package com.pikafit.movil.core.datos.remoto.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ArchivoResultadoDto(
    val codigo: String,
    val nombre: String,
    @SerialName("tamano_texto") val tamanoTexto: String = "",
    @SerialName("subido_en") val subidoEn: String = "",
)

/** "Mis resultados" (MisResultadosResponse del back). */
@Serializable
data class MisResultadosDto(
    val estado: String,
    val mensaje: String = "",
    @SerialName("maximo_archivos") val maximoArchivos: Int = 0,
    @SerialName("tamano_maximo_mb") val tamanoMaximoMb: Int = 0,
    val archivos: List<ArchivoResultadoDto> = emptyList(),
)
