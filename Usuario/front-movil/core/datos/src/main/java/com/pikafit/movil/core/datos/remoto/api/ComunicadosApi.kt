package com.pikafit.movil.core.datos.remoto.api

import com.pikafit.movil.core.datos.remoto.dto.ComunicadoDto
import com.pikafit.movil.core.datos.remoto.dto.ComunicadosDto
import com.pikafit.movil.core.datos.remoto.dto.NoLeidosDto
import com.pikafit.movil.core.red.RutasApi
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ComunicadosApi {

    @GET(RutasApi.COMUNICADOS)
    suspend fun listar(@Query("pagina") pagina: Int): ComunicadosDto

    @GET(RutasApi.COMUNICADO)
    suspend fun detalle(@Path("identificador") identificador: String): ComunicadoDto

    @GET(RutasApi.COMUNICADOS_NO_LEIDOS)
    suspend fun noLeidos(): NoLeidosDto

    @POST(RutasApi.COMUNICADOS_VISTOS)
    suspend fun marcarVistos()
}
