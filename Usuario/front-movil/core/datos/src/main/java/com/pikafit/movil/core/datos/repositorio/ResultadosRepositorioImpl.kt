package com.pikafit.movil.core.datos.repositorio

import com.pikafit.movil.core.datos.di.DespachadorIo
import com.pikafit.movil.core.datos.remoto.CuerpoConAvance
import com.pikafit.movil.core.datos.remoto.api.ResultadosApi
import com.pikafit.movil.core.datos.remoto.mapeador.aDominio
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.ArchivoLocal
import com.pikafit.movil.core.dominio.modelo.MisResultados
import com.pikafit.movil.core.dominio.modelo.ProgresoSubida
import com.pikafit.movil.core.dominio.repositorio.ResultadosRepositorio
import com.pikafit.movil.core.red.Llamada
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

internal class ResultadosRepositorioImpl @Inject constructor(
    private val api: ResultadosApi,
    private val llamada: Llamada,
    @param:DespachadorIo private val io: CoroutineDispatcher,
) : ResultadosRepositorio {

    override suspend fun ver(): Resultado<MisResultados> = withContext(io) {
        llamada { api.ver().aDominio() }
    }

    override fun subir(archivos: List<ArchivoLocal>): Flow<ProgresoSubida> = channelFlow {
        val total = archivos.sumOf { it.contenido.size.toLong() }.coerceAtLeast(1)
        val enviados = AtomicLong(0)
        val partes = archivos.map { archivo ->
            val cuerpo = CuerpoConAvance(archivo.contenido, archivo.tipo.toMediaTypeOrNull()) { bytes ->
                // Nunca llega al 100 % antes de que el back responda
                val fraccion = (enviados.addAndGet(bytes.toLong()).toFloat() / total).coerceAtMost(0.99f)
                trySend(ProgresoSubida.Avance(fraccion))
            }
            MultipartBody.Part.createFormData(CAMPO, archivo.nombre, cuerpo)
        }
        when (val resultado = llamada { api.subir(partes).aDominio() }) {
            is Resultado.Exito -> send(ProgresoSubida.Lista(resultado.valor))
            is Resultado.Fallo -> {
                // Si rechazó un archivo, dice cuál y por qué; si no, el mensaje general
                val mensajes = resultado.error.errores[CAMPO].orEmpty().ifEmpty { listOf(resultado.error.mensaje) }
                send(ProgresoSubida.Fallida(mensajes))
            }
        }
    }.flowOn(io)

    override suspend fun archivo(codigo: String): Resultado<ByteArray> = withContext(io) {
        llamada { api.archivo(codigo).use { it.bytes() } }
    }

    override suspend fun eliminar(codigo: String): Resultado<MisResultados> = withContext(io) {
        llamada { api.eliminar(codigo).aDominio() }
    }

    private companion object {
        const val CAMPO = "archivos"
    }
}
