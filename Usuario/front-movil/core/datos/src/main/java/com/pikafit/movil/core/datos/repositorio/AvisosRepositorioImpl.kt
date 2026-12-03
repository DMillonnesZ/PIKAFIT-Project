package com.pikafit.movil.core.datos.repositorio

import com.pikafit.movil.core.datos.di.DespachadorIo
import com.pikafit.movil.core.datos.local.MarcaAvisos
import com.pikafit.movil.core.datos.remoto.api.SesionApi
import com.pikafit.movil.core.datos.remoto.mapeador.aDominio
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.Aviso
import com.pikafit.movil.core.dominio.repositorio.AvisosRepositorio
import com.pikafit.movil.core.red.FuenteTokens
import com.pikafit.movil.core.red.Llamada
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Comunicados nuevos desde la última revisión; la red renueva el token si venció. */
internal class AvisosRepositorioImpl @Inject constructor(
    private val api: SesionApi,
    private val tokens: FuenteTokens,
    private val marca: MarcaAvisos,
    private val llamada: Llamada,
    @param:DespachadorIo private val io: CoroutineDispatcher,
) : AvisosRepositorio {

    override suspend fun nuevos(): Resultado<List<Aviso>> = withContext(io) {
        if (tokens.renovacion == null) return@withContext Resultado.Exito(emptyList())
        when (val resultado = llamada { api.avisos(marca.desde) }) {
            is Resultado.Exito -> {
                marca.desde = resultado.valor.revisadoEn
                Resultado.Exito(resultado.valor.comunicados.map { it.aDominio() })
            }
            is Resultado.Fallo -> resultado
        }
    }
}
