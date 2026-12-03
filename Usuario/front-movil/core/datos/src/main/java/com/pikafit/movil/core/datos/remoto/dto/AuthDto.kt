package com.pikafit.movil.core.datos.remoto.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Contratos de la API de cuenta (AuthRequests y AuthResponses del back), en snake_case como el JSON

@Serializable
data class PeticionInicioSesion(val correo: String, val contrasena: String)

@Serializable
data class PeticionGoogle(@SerialName("id_token") val idToken: String)

@Serializable
data class PeticionRenovacion(@SerialName("token_renovacion") val tokenRenovacion: String)

@Serializable
data class PeticionCorreo(val correo: String)

@Serializable
data class PeticionCodigo(val correo: String, val codigo: String)

@Serializable
data class PeticionActivacion(
    val autorizacion: String,
    val contrasena: String,
    @SerialName("acepta_terminos") val aceptaTerminos: Boolean,
)

@Serializable
data class PeticionNuevaContrasena(val autorizacion: String, val contrasena: String)

@Serializable
data class SocioDto(
    val identificador: String,
    val nombres: String,
    val apellidos: String,
    val correo: String,
    val pendientes: List<String> = emptyList(),
)

/** Inicio de sesión, activación y renovación: el token de renovación cambia en cada uso. */
@Serializable
data class SesionDto(
    @SerialName("token_acceso") val tokenAcceso: String,
    @SerialName("token_renovacion") val tokenRenovacion: String,
    val socio: SocioDto,
)

@Serializable
data class AutorizacionDto(val autorizacion: String)
