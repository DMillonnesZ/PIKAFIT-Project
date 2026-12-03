package com.pikafit.movil.core.datos.remoto.api

import com.pikafit.movil.core.datos.remoto.dto.PaseDto
import com.pikafit.movil.core.red.RutasApi
import retrofit2.http.POST

interface PaseApi {
    @POST(RutasApi.PASE)
    suspend fun generar(): PaseDto
}
