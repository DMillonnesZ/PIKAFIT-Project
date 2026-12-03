package com.pikafit.movil.core.datos.remoto.api

import com.pikafit.movil.core.datos.remoto.dto.MisResultadosDto
import com.pikafit.movil.core.red.RutasApi
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Streaming

interface ResultadosApi {

    @GET(RutasApi.RESULTADOS)
    suspend fun ver(): MisResultadosDto

    /** Campo "archivos" repetido, uno por PDF. */
    @Multipart
    @POST(RutasApi.RESULTADOS)
    suspend fun subir(@Part archivos: List<MultipartBody.Part>): MisResultadosDto

    @Streaming
    @Headers("Accept: application/pdf")
    @GET(RutasApi.RESULTADO_ARCHIVO)
    suspend fun archivo(@Path("codigo") codigo: String): ResponseBody

    @DELETE(RutasApi.RESULTADO)
    suspend fun eliminar(@Path("codigo") codigo: String): MisResultadosDto
}
