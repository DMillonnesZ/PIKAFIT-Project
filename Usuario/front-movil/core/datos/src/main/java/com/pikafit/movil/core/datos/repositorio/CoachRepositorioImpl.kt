package com.pikafit.movil.core.datos.repositorio

import com.pikafit.movil.core.datos.di.DespachadorIo
import com.pikafit.movil.core.datos.local.PreferenciasCoach
import com.pikafit.movil.core.datos.remoto.api.CoachApi
import com.pikafit.movil.core.datos.remoto.dto.ConversacionCoachDto
import com.pikafit.movil.core.datos.remoto.dto.MensajeCoachDto
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.ArchivoLocal
import com.pikafit.movil.core.dominio.modelo.MensajeCoach
import com.pikafit.movil.core.dominio.modelo.ModeloCoach
import com.pikafit.movil.core.dominio.repositorio.CoachRepositorio
import com.pikafit.movil.core.red.Llamada
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

internal class CoachRepositorioImpl @Inject constructor(
    private val api: CoachApi,
    private val preferencias: PreferenciasCoach,
    private val json: Json,
    private val llamada: Llamada,
    @param:DespachadorIo private val io: CoroutineDispatcher,
) : CoachRepositorio {

    override var modelo: ModeloCoach
        get() = ModeloCoach.de(preferencias.modelo)
        set(valor) {
            preferencias.modelo = valor.clave
        }

    override suspend fun responder(
        conversacion: List<MensajeCoach>,
        adjuntos: List<ArchivoLocal>,
        modelo: ModeloCoach,
    ): Resultado<String> = withContext(io) {
        val ultimo = conversacion.lastIndex
        // Los mensajes vacíos de antes no aportan nada: solo el último puede ir sin texto (si lleva archivos)
        val mensajes = conversacion.mapIndexedNotNull { indice, mensaje ->
            val texto = if (indice == ultimo) mensaje.texto else textoParaEnviar(mensaje)
            if (indice != ultimo && texto.isBlank()) null else MensajeCoachDto(if (mensaje.delSocio) SOCIO else COACH, texto)
        }
        val cuerpo = json.encodeToString(ConversacionCoachDto.serializer(), ConversacionCoachDto(mensajes, modelo.clave))
        val parteConversacion = MultipartBody.Part.createFormData(
            "conversacion",
            null,
            cuerpo.toRequestBody("application/json".toMediaType()),
        )
        val partesAdjuntos = adjuntos.map { archivo ->
            MultipartBody.Part.createFormData("adjuntos", archivo.nombre, archivo.contenido.toRequestBody(archivo.tipo.toMediaTypeOrNull()))
        }
        llamada { api.responder(parteConversacion, partesAdjuntos).respuesta }
    }

    override suspend fun transcribir(audio: ByteArray): Resultado<String> = withContext(io) {
        val parte = MultipartBody.Part.createFormData("audio", "audio.wav", audio.toRequestBody("audio/wav".toMediaType()))
        llamada { api.transcribir(parte).texto }
    }

    /** Un mensaje anterior que solo llevó archivos se envía diciendo qué mandó. */
    private fun textoParaEnviar(mensaje: MensajeCoach): String =
        if (mensaje.texto.isNotBlank() || mensaje.adjuntos.isEmpty()) {
            mensaje.texto
        } else {
            "(Te envié: ${mensaje.adjuntos.joinToString(", ")})"
        }

    private companion object {
        const val SOCIO = "socio"
        const val COACH = "coach"
    }
}
