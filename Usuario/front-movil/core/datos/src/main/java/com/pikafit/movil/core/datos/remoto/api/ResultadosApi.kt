package com.pikafit.movil.core.datos.remoto.api

import com.pikafit.movil.core.datos.remoto.dto.MisResultadosDto
import com.pikafit.movil.core.red.RutasApi
import okhttp3.MultipartBody
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface ResultadosApi {

    @GET(RutasApi.RESULTADOS)
    suspend fun ver(): MisResultadosDto

    /** Campo "archivos" repetido, uno por PDF. */
    @Multipart
    @POST(RutasApi.RESULTADOS)
    suspend fun subir(@Part archivos: List<MultipartBody.Part>): MisResultadosDto
}
