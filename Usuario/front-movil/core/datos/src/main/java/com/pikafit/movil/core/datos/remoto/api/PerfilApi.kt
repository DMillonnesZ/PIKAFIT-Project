package com.pikafit.movil.core.datos.remoto.api

import com.pikafit.movil.core.datos.remoto.dto.PerfilDto
import com.pikafit.movil.core.datos.remoto.dto.PeticionCambioContrasena
import com.pikafit.movil.core.datos.remoto.dto.PeticionPerfil
import com.pikafit.movil.core.datos.remoto.dto.SesionDto
import com.pikafit.movil.core.red.RutasApi
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part

interface PerfilApi {

    @GET(RutasApi.SOCIO)
    suspend fun obtener(): PerfilDto

    @PATCH(RutasApi.SOCIO)
    suspend fun guardar(@Body peticion: PeticionPerfil): PerfilDto

    /** Campo "foto": JPEG ya reducido. */
    @Multipart
    @POST(RutasApi.SOCIO_FOTO)
    suspend fun subirFoto(@Part foto: MultipartBody.Part): PerfilDto

    @DELETE(RutasApi.SOCIO_FOTO)
    suspend fun quitarFoto(): PerfilDto

    /** Devuelve una sesión nueva para este celular (las demás se cierran). */
    @POST(RutasApi.SESION_CONTRASENA)
    suspend fun cambiarContrasena(@Body peticion: PeticionCambioContrasena): SesionDto
}
