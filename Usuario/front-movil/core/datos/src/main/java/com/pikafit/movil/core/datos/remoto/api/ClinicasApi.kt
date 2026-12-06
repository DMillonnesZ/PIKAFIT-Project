package com.pikafit.movil.core.datos.remoto.api

import com.pikafit.movil.core.datos.remoto.dto.AtencionDto
import com.pikafit.movil.core.datos.remoto.dto.ClinicasCercanasDto
import com.pikafit.movil.core.datos.remoto.dto.ComoLlegarDto
import com.pikafit.movil.core.datos.remoto.dto.DetalleClinicaDto
import com.pikafit.movil.core.datos.remoto.dto.PeticionEscaneo
import com.pikafit.movil.core.red.RutasApi
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Clínicas afiliadas y la atención del chequeo. La ubicación es opcional: sin ella el back usa la sede. */
interface ClinicasApi {

    @GET(RutasApi.CLINICAS_CERCANAS)
    suspend fun cercanas(
        @Query("latitud") latitud: Double?,
        @Query("longitud") longitud: Double?,
        @Query("buscar") buscar: String?,
        @Query("con_servicio") conServicio: Boolean?,
    ): ClinicasCercanasDto

    @GET(RutasApi.CLINICA)
    suspend fun detalle(
        @Path("identificador") identificador: String,
        @Query("latitud") latitud: Double?,
        @Query("longitud") longitud: Double?,
    ): DetalleClinicaDto

    @GET(RutasApi.CLINICA_RUTA)
    suspend fun comoLlegar(
        @Path("identificador") identificador: String,
        @Query("latitud") latitud: Double?,
        @Query("longitud") longitud: Double?,
    ): ComoLlegarDto

    @POST(RutasApi.CLINICA_ATENCION)
    suspend fun pedirAtencion(@Path("identificador") identificador: String): AtencionDto

    /** 204 si no tiene una pendiente hoy: por eso devuelve la respuesta completa. */
    @GET(RutasApi.ATENCION)
    suspend fun atencionActual(
        @Query("latitud") latitud: Double?,
        @Query("longitud") longitud: Double?,
    ): Response<AtencionDto>

    @POST(RutasApi.ATENCION_ESCANEO)
    suspend fun escanearQr(@Body peticion: PeticionEscaneo): AtencionDto

    @DELETE(RutasApi.ATENCION)
    suspend fun cancelarAtencion()
}
