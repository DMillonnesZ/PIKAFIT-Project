package com.pikafit.movil.core.datos.repositorio

import com.pikafit.movil.core.datos.di.DespachadorIo
import com.pikafit.movil.core.datos.remoto.api.RutinasApi
import com.pikafit.movil.core.datos.remoto.dto.PeticionRecomendacion
import com.pikafit.movil.core.datos.remoto.mapeador.aDominio
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.CatalogoRutinas
import com.pikafit.movil.core.dominio.modelo.Objetivo
import com.pikafit.movil.core.dominio.modelo.Recomendacion
import com.pikafit.movil.core.dominio.modelo.RutinaDetalle
import com.pikafit.movil.core.dominio.repositorio.RutinasRepositorio
import com.pikafit.movil.core.red.Llamada
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

internal class RutinasRepositorioImpl @Inject constructor(
    private val api: RutinasApi,
    private val llamada: Llamada,
    @param:DespachadorIo private val io: CoroutineDispatcher,
) : RutinasRepositorio {

    override suspend fun recomendacion(): Resultado<Recomendacion> = withContext(io) {
        llamada { api.recomendacion().aDominio() }
    }

    override suspend fun catalogo(): Resultado<CatalogoRutinas> = withContext(io) {
        llamada { api.catalogo().aDominio() }
    }

    override suspend fun detalle(codigo: String): Resultado<RutinaDetalle> = withContext(io) {
        llamada { api.detalle(codigo).aDominio() }
    }

    override suspend fun analizar(objetivo: Objetivo?): Resultado<Recomendacion> = withContext(io) {
        llamada { api.analizar(PeticionRecomendacion(objetivo?.clave)).aDominio() }
    }
}
