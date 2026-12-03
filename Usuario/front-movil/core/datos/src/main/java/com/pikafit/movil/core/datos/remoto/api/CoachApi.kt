package com.pikafit.movil.core.datos.remoto.api

import com.pikafit.movil.core.datos.remoto.dto.RespuestaCoachDto
import com.pikafit.movil.core.datos.remoto.dto.TranscripcionDto
import com.pikafit.movil.core.red.EsperaLarga
import com.pikafit.movil.core.red.RutasApi
import okhttp3.MultipartBody
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface CoachApi {

    /** "conversacion" (JSON) y "adjuntos" (fotos o PDF): la IA puede tardar en leerlos. */
    @EsperaLarga(segundos = 75)
    @Multipart
    @POST(RutasApi.COACH_MENSAJES)
    suspend fun responder(
        @Part conversacion: MultipartBody.Part,
        @Part adjuntos: List<MultipartBody.Part>,
    ): RespuestaCoachDto

    /** "audio": WAV de hasta un minuto. */
    @EsperaLarga(segundos = 75)
    @Multipart
    @POST(RutasApi.COACH_TRANSCRIPCION)
    suspend fun transcribir(@Part audio: MultipartBody.Part): TranscripcionDto
}
