package com.pikafit.movil.core.datos.remoto.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AvisoDto(
    val identificador: String = "",
    val titulo: String,
    val mensaje: String = "",
    val tipo: String = "",
    @SerialName("tipo_texto") val tipoTexto: String = "",
)

/** revisado_en va como "desde" en la siguiente consulta. */
@Serializable
data class AvisosDto(
    val comunicados: List<AvisoDto> = emptyList(),
    @SerialName("revisado_en") val revisadoEn: String,
)
