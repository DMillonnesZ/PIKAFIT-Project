package com.pikafit.movil.core.datos.remoto.api

import com.pikafit.movil.core.datos.remoto.dto.AutorizacionDto
import com.pikafit.movil.core.datos.remoto.dto.PeticionActivacion
import com.pikafit.movil.core.datos.remoto.dto.PeticionCodigo
import com.pikafit.movil.core.datos.remoto.dto.PeticionCorreo
import com.pikafit.movil.core.datos.remoto.dto.PeticionGoogle
import com.pikafit.movil.core.datos.remoto.dto.PeticionInicioSesion
import com.pikafit.movil.core.datos.remoto.dto.PeticionNuevaContrasena
import com.pikafit.movil.core.datos.remoto.dto.PeticionRenovacion
import com.pikafit.movil.core.datos.remoto.dto.SesionDto
import com.pikafit.movil.core.red.Publica
import com.pikafit.movil.core.red.RutasApi
import retrofit2.http.Body
import retrofit2.http.POST

/** Cuenta del socio: todo es público (todavía no hay sesión). */
interface AuthApi {

    @Publica
    @POST(RutasApi.SESION)
    suspend fun iniciarSesion(@Body peticion: PeticionInicioSesion): SesionDto

    @Publica
    @POST(RutasApi.SESION_GOOGLE)
    suspend fun iniciarConGoogle(@Body peticion: PeticionGoogle): SesionDto

    @Publica
    @POST(RutasApi.CIERRE)
    suspend fun cerrarSesion(@Body peticion: PeticionRenovacion)

    @Publica
    @POST(RutasApi.ACTIVACION_VERIFICACION)
    suspend fun verificarActivacion(@Body peticion: PeticionCodigo): AutorizacionDto

    @Publica
    @POST(RutasApi.ACTIVACION)
    suspend fun activar(@Body peticion: PeticionActivacion): SesionDto

    @Publica
    @POST(RutasApi.RECUPERACION)
    suspend fun solicitarRecuperacion(@Body peticion: PeticionCorreo)

    @Publica
    @POST(RutasApi.RECUPERACION_VERIFICACION)
    suspend fun verificarRecuperacion(@Body peticion: PeticionCodigo): AutorizacionDto

    @Publica
    @POST(RutasApi.RECUPERACION_CONTRASENA)
    suspend fun cambiarContrasena(@Body peticion: PeticionNuevaContrasena)
}
