package com.pikafit.movil.core.datos.remoto.api

import com.pikafit.movil.core.datos.remoto.dto.AvisosDto
import com.pikafit.movil.core.datos.remoto.dto.SocioDto
import com.pikafit.movil.core.red.RutasApi
import retrofit2.http.GET
import retrofit2.http.Query

/** Con sesión: quién es (y sus pendientes) y los comunicados para avisar. */
interface SesionApi {

    @GET(RutasApi.ESTADO_SESION)
    suspend fun estado(): SocioDto

    @GET(RutasApi.AVISOS)
    suspend fun avisos(@Query("desde") desde: String?): AvisosDto
}
