package com.pikafit.movil.core.datos.repositorio

import com.pikafit.movil.core.datos.di.DespachadorIo
import com.pikafit.movil.core.datos.remoto.api.PaseApi
import com.pikafit.movil.core.datos.remoto.mapeador.aDominio
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.Pase
import com.pikafit.movil.core.dominio.repositorio.PaseRepositorio
import com.pikafit.movil.core.red.Llamada
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

internal class PaseRepositorioImpl @Inject constructor(
    private val api: PaseApi,
    private val llamada: Llamada,
    @param:DespachadorIo private val io: CoroutineDispatcher,
) : PaseRepositorio {

    override suspend fun generar(): Resultado<Pase> = withContext(io) {
        llamada { api.generar().aDominio() }
    }
}
