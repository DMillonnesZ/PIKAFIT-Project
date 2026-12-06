package com.pikafit.movil.core.datos.repositorio

import com.pikafit.movil.core.datos.di.DespachadorIo
import com.pikafit.movil.core.datos.remoto.api.AuthApi
import com.pikafit.movil.core.datos.remoto.dto.PeticionCodigo
import com.pikafit.movil.core.datos.remoto.dto.PeticionCorreo
import com.pikafit.movil.core.datos.remoto.dto.PeticionNuevaContrasena
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.repositorio.CuentaRepositorio
import com.pikafit.movil.core.red.Llamada
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

internal class CuentaRepositorioImpl @Inject constructor(
    private val auth: AuthApi,
    private val llamada: Llamada,
    @param:DespachadorIo private val io: CoroutineDispatcher,
) : CuentaRepositorio {

    override suspend fun verificarActivacion(correo: String, codigo: String): Resultado<String> = withContext(io) {
        llamada { auth.verificarActivacion(PeticionCodigo(correo.trim(), codigo)).autorizacion }
    }

    override suspend fun solicitarRecuperacion(correo: String): Resultado<Unit> = withContext(io) {
        llamada { auth.solicitarRecuperacion(PeticionCorreo(correo.trim())) }
    }

    override suspend fun verificarRecuperacion(correo: String, codigo: String): Resultado<String> = withContext(io) {
        llamada { auth.verificarRecuperacion(PeticionCodigo(correo.trim(), codigo)).autorizacion }
    }

    override suspend fun cambiarContrasena(autorizacion: String, contrasena: String): Resultado<Unit> =
        withContext(io) {
            llamada { auth.cambiarContrasena(PeticionNuevaContrasena(autorizacion, contrasena)) }
        }
}
