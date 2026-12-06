package com.pikafit.movil.core.red

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import java.io.IOException

/**
 * Ante un 401 renueva el token de acceso con el de renovación y repite la petición una sola vez. Una sola
 * renovación a la vez: si tres peticiones reciben 401 juntas, la primera renueva y las otras usan el token nuevo.
 * Si la renovación es rechazada, borra los tokens y avisa que la sesión venció.
 */
internal class AutenticadorRenovacion(
    private val tokens: FuenteTokens,
    private val eventos: EventosSesion,
    private val json: Json,
    private val urlRenovacion: String,
    private val clienteSinAutenticador: OkHttpClient,
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        val peticion = response.request
        if (peticion.esPublica() || response.priorResponse != null) return null

        val nuevo = synchronized(this) {
            val usado = peticion.header(InterceptorToken.CABECERA)?.removePrefix("Bearer ")
            val actual = tokens.acceso
            // Otra petición ya lo renovó mientras esta esperaba: se repite con el nuevo
            if (actual != null && actual != usado) actual else renovar()
        } ?: return null
        return peticion.newBuilder().header(InterceptorToken.CABECERA, "Bearer $nuevo").build()
    }

    /** El token de acceso nuevo, o null si no se pudo (sin red: la sesión sigue; rechazada: venció). */
    private fun renovar(): String? {
        val renovacion = tokens.renovacion ?: return null
        val cuerpo = json.encodeToString(PeticionRenovacion.serializer(), PeticionRenovacion(renovacion))
            .toRequestBody(TIPO_JSON)
        val llamada = Request.Builder().url(urlRenovacion).post(cuerpo).build()
        return try {
            clienteSinAutenticador.newCall(llamada).execute().use { respuesta ->
                when {
                    respuesta.isSuccessful -> {
                        val sesion = json.decodeFromString(TokensSesion.serializer(), respuesta.body?.string().orEmpty())
                        // El token de renovación cambia en cada uso: se guardan los dos
                        tokens.guardar(sesion.acceso, sesion.renovacion)
                        sesion.acceso
                    }
                    respuesta.code in 400..499 -> {
                        tokens.limpiar()
                        eventos.sesionVencida()
                        null
                    }
                    else -> null
                }
            }
        } catch (error: IOException) {
            null
        }
    }

    @Serializable
    private data class PeticionRenovacion(@SerialName("token_renovacion") val tokenRenovacion: String)

    @Serializable
    private data class TokensSesion(
        @SerialName("token_acceso") val acceso: String,
        @SerialName("token_renovacion") val renovacion: String,
    )

    private companion object {
        val TIPO_JSON = "application/json; charset=utf-8".toMediaType()
    }
}
