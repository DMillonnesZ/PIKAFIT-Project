package com.pikafit.movil.core.datos.repositorio

import com.pikafit.movil.core.datos.di.DespachadorIo
import com.pikafit.movil.core.datos.remoto.api.ComunicadosApi
import com.pikafit.movil.core.datos.remoto.mapeador.aDominio
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.Comunicado
import com.pikafit.movil.core.dominio.modelo.PaginaComunicados
import com.pikafit.movil.core.dominio.repositorio.ComunicadosRepositorio
import com.pikafit.movil.core.red.Llamada
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** Uno solo para toda la app: el número de no leídos lo comparten la barra de secciones y la pantalla de comunicados. */
@Singleton
internal class ComunicadosRepositorioImpl @Inject constructor(
    private val api: ComunicadosApi,
    private val llamada: Llamada,
    @param:DespachadorIo private val io: CoroutineDispatcher,
) : ComunicadosRepositorio {

    private val _noLeidos = MutableStateFlow(0)
    override val noLeidos: StateFlow<Int> = _noLeidos.asStateFlow()

    override suspend fun contar() {
        // Sin conexión se queda con lo que sabía: la siguiente vuelta lo intenta de nuevo
        val resultado = withContext(io) { llamada { api.noLeidos().cantidad } }
        if (resultado is Resultado.Exito) _noLeidos.value = resultado.valor
    }

    override suspend fun marcarVistos() {
        _noLeidos.value = 0
        // Si no se pudo marcar, la siguiente cuenta los vuelve a mostrar
        withContext(io) { llamada { api.marcarVistos() } }
    }

    override suspend fun listar(pagina: Int): Resultado<PaginaComunicados> = withContext(io) {
        llamada { api.listar(pagina).aDominio() }
    }

    override suspend fun detalle(identificador: String): Resultado<Comunicado> = withContext(io) {
        llamada { api.detalle(identificador).aDominio() }
    }
}
