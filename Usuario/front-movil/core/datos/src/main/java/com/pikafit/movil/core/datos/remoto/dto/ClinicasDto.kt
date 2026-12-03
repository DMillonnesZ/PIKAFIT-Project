package com.pikafit.movil.core.datos.remoto.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Contratos de la API de clínicas (clinica/infrastructure/web/dto del back), en snake_case como el JSON

@Serializable
data class ClinicaResumenDto(
    val identificador: String,
    val nombre: String,
    val direccion: String = "",
    val distrito: String = "",
    @SerialName("distancia_texto") val distanciaTexto: String? = null,
    @SerialName("horario_resumen") val horarioResumen: String = "",
    @SerialName("abierta_ahora") val abiertaAhora: Boolean = false,
    @SerialName("foto_url") val fotoUrl: String? = null,
)

@Serializable
data class ClinicasCercanasDto(
    val origen: String,
    val mensaje: String = "",
    val clinicas: List<ClinicaResumenDto> = emptyList(),
)

@Serializable
data class DiaHorarioDto(
    val nombre: String,
    val abierto: Boolean,
    val apertura: String? = null,
    val cierre: String? = null,
)

@Serializable
data class DetalleClinicaDto(
    val identificador: String,
    val nombre: String,
    val descripcion: String = "",
    val direccion: String = "",
    val distrito: String = "",
    val provincia: String = "",
    val telefono: String? = null,
    @SerialName("foto_url") val fotoUrl: String? = null,
    val horario: List<DiaHorarioDto> = emptyList(),
    @SerialName("abierta_ahora") val abiertaAhora: Boolean = false,
    val guia: List<String> = emptyList(),
    @SerialName("mapa_url") val mapaUrl: String = "",
    @SerialName("distancia_texto") val distanciaTexto: String? = null,
)

@Serializable
data class IndicacionDto(
    val texto: String,
    @SerialName("distancia_texto") val distanciaTexto: String? = null,
    val icono: String = "",
)

@Serializable
data class OpcionRutaDto(
    val modo: String,
    val nombre: String,
    val disponible: Boolean,
    @SerialName("duracion_texto") val duracionTexto: String? = null,
    @SerialName("distancia_texto") val distanciaTexto: String? = null,
    val indicaciones: List<IndicacionDto> = emptyList(),
    @SerialName("mapa_url") val mapaUrl: String = "",
    val mensaje: String? = null,
    /** Pares [latitud, longitud]. */
    val trazo: List<List<Double>> = emptyList(),
)

@Serializable
data class PuntoRutaDto(val nombre: String, val latitud: Double, val longitud: Double)

@Serializable
data class ComoLlegarDto(
    val origen: String,
    val desde: PuntoRutaDto,
    val hasta: PuntoRutaDto,
    val mensaje: String = "",
    val opciones: List<OpcionRutaDto> = emptyList(),
)

@Serializable
data class ClinicaDeAtencionDto(val identificador: String? = null, val nombre: String)

@Serializable
data class AtencionDto(
    val codigo: String,
    val clinica: ClinicaDeAtencionDto,
    val estado: String,
    val mensaje: String = "",
    @SerialName("en_la_clinica") val enLaClinica: Boolean? = null,
)

@Serializable
data class PeticionEscaneo(val qr: String)
