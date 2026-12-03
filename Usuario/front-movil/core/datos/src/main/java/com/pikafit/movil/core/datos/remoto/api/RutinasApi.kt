package com.pikafit.movil.core.datos.remoto.api

import com.pikafit.movil.core.datos.remoto.dto.CatalogoRutinasDto
import com.pikafit.movil.core.datos.remoto.dto.PeticionRecomendacion
import com.pikafit.movil.core.datos.remoto.dto.RecomendacionDto
import com.pikafit.movil.core.datos.remoto.dto.RutinaDetalleDto
import com.pikafit.movil.core.red.EsperaLarga
import com.pikafit.movil.core.red.RutasApi
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface RutinasApi {

    @GET(RutasApi.RECOMENDACION)
    suspend fun recomendacion(): RecomendacionDto

    @GET(RutasApi.RUTINAS)
    suspend fun catalogo(): CatalogoRutinasDto

    @GET(RutasApi.RUTINA)
    suspend fun detalle(@Path("codigo") codigo: String): RutinaDetalleDto

    /** La IA lee sus resultados: puede tardar hasta un minuto. */
    @EsperaLarga(segundos = 75)
    @POST(RutasApi.RECOMENDACION)
    suspend fun analizar(@Body peticion: PeticionRecomendacion): RecomendacionDto
}
