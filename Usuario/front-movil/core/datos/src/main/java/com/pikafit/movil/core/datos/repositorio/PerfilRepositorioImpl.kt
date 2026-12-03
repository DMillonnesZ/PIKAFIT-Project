package com.pikafit.movil.core.datos.repositorio

import com.pikafit.movil.core.datos.di.DespachadorIo
import com.pikafit.movil.core.datos.remoto.api.PerfilApi
import com.pikafit.movil.core.datos.remoto.dto.PeticionCambioContrasena
import com.pikafit.movil.core.datos.remoto.mapeador.aDominio
import com.pikafit.movil.core.datos.remoto.mapeador.aDto
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.ArchivoLocal
import com.pikafit.movil.core.dominio.modelo.CambiosPerfil
import com.pikafit.movil.core.dominio.modelo.Perfil
import com.pikafit.movil.core.dominio.repositorio.PerfilRepositorio
import com.pikafit.movil.core.red.FuenteTokens
import com.pikafit.movil.core.red.Llamada
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

internal class PerfilRepositorioImpl @Inject constructor(
    private val api: PerfilApi,
    private val tokens: FuenteTokens,
    private val llamada: Llamada,
    @param:DespachadorIo private val io: CoroutineDispatcher,
) : PerfilRepositorio {

    override suspend fun obtener(): Resultado<Perfil> = withContext(io) {
        llamada { api.obtener().aDominio() }
    }

    override suspend fun guardar(cambios: CambiosPerfil): Resultado<Perfil> = withContext(io) {
        llamada { api.guardar(cambios.aDto()).aDominio() }
    }

    override suspend fun subirFoto(foto: ArchivoLocal): Resultado<Perfil> = withContext(io) {
        val parte = MultipartBody.Part.createFormData(
            "foto",
            foto.nombre,
            foto.contenido.toRequestBody(foto.tipo.toMediaTypeOrNull()),
        )
        llamada { api.subirFoto(parte).aDominio() }
    }

    override suspend fun quitarFoto(): Resultado<Perfil> = withContext(io) {
        llamada { api.quitarFoto().aDominio() }
    }

    override suspend fun cambiarContrasena(actual: String, nueva: String): Resultado<Unit> = withContext(io) {
        llamada {
            val sesion = api.cambiarContrasena(PeticionCambioContrasena(actual, nueva))
            // Las demás sesiones se cerraron: este celular sigue con la nueva
            tokens.guardar(sesion.tokenAcceso, sesion.tokenRenovacion)
        }
    }
}
