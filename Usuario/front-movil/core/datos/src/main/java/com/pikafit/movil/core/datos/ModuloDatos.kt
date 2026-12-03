package com.pikafit.movil.core.datos

import com.pikafit.movil.core.datos.local.MarcaAvisos
import com.pikafit.movil.core.datos.remoto.api.AuthApi
import com.pikafit.movil.core.datos.remoto.api.SesionApi
import com.pikafit.movil.core.datos.repositorio.AvisosRepositorioImpl
import com.pikafit.movil.core.datos.repositorio.CuentaRepositorioImpl
import com.pikafit.movil.core.datos.repositorio.SesionRepositorioImpl
import com.pikafit.movil.core.dominio.repositorio.AvisosRepositorio
import com.pikafit.movil.core.dominio.repositorio.CuentaRepositorio
import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio
import com.pikafit.movil.core.red.ClienteApi
import com.pikafit.movil.core.red.FuenteTokens
import com.pikafit.movil.core.red.Llamada
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope

/**
 * Arma los repositorios. Afuera solo se ven los contratos del dominio: si la fuente de los datos cambia (otra API,
 * caché local, otra base), se cambia aquí y el resto de la app no se entera. Cada repositorio se crea una sola vez y
 * se comparte.
 */
class ModuloDatos(
    cliente: ClienteApi,
    tokens: FuenteTokens,
    marcaAvisos: MarcaAvisos,
    io: CoroutineDispatcher,
    alcance: CoroutineScope,
) {
    private val llamada = Llamada(cliente.json, cliente.eventos)
    private val auth: AuthApi = cliente.crear()
    private val sesionApi: SesionApi = cliente.crear()

    val sesion: SesionRepositorio by lazy {
        SesionRepositorioImpl(auth, sesionApi, tokens, llamada, io, cliente.eventos, alcance)
    }

    val cuenta: CuentaRepositorio by lazy { CuentaRepositorioImpl(auth, llamada, io) }

    val avisos: AvisosRepositorio by lazy { AvisosRepositorioImpl(sesionApi, tokens, marcaAvisos, llamada, io) }
}
