package com.pikafit.movil.core.datos.remoto.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Contratos de comunicados, perfil y Coach IA (ComunicadoResponse, PerfilResponse y CoachResponse del back)

@Serializable
data class ComunicadoDto(
    val identificador: String,
    val titulo: String,
    val mensaje: String = "",
    val tipo: String = "aviso",
    @SerialName("tipo_texto") val tipoTexto: String = "",
    @SerialName("foto_url") val fotoUrl: String? = null,
    @SerialName("publicado_en") val publicadoEn: String? = null,
    @SerialName("fecha_texto") val fechaTexto: String = "",
)

@Serializable
data class ComunicadosDto(
    val pagina: Int = 1,
    @SerialName("hay_mas") val hayMas: Boolean = false,
    val comunicados: List<ComunicadoDto> = emptyList(),
)

@Serializable
data class NoLeidosDto(val cantidad: Int = 0)

@Serializable
data class SedePerfilDto(val identificador: String = "", val nombre: String = "")

@Serializable
data class MembresiaDto(val plan: String? = null, val vigente: Boolean = false)

@Serializable
data class PerfilDto(
    val identificador: String,
    val nombres: String = "",
    val apellidos: String = "",
    val correo: String = "",
    val telefono: String? = null,
    val sede: SedePerfilDto? = null,
    val membresia: MembresiaDto? = null,
    @SerialName("fecha_nacimiento") val fechaNacimiento: String? = null,
    @SerialName("peso_kg") val pesoKg: Double? = null,
    @SerialName("altura_cm") val alturaCm: Int? = null,
    val imc: Double? = null,
    val objetivo: String? = null,
    val alergias: String? = null,
    @SerialName("foto_url") val fotoUrl: String? = null,
)

/** El formulario completo: lo que no se envía (null) se quita. */
@Serializable
data class PeticionPerfil(
    val telefono: String,
    @SerialName("fecha_nacimiento") val fechaNacimiento: String? = null,
    @SerialName("peso_kg") val pesoKg: Double? = null,
    @SerialName("altura_cm") val alturaCm: Int? = null,
    val objetivo: String? = null,
    val alergias: String? = null,
)

@Serializable
data class PeticionCambioContrasena(val actual: String, val nueva: String)

@Serializable
data class MensajeCoachDto(val rol: String, val texto: String)

@Serializable
data class ConversacionCoachDto(val mensajes: List<MensajeCoachDto>, val modelo: String)

@Serializable
data class RespuestaCoachDto(val respuesta: String = "")

@Serializable
data class TranscripcionDto(val texto: String = "")
