package com.pikafit.movil.core.datos.repositorio

import com.pikafit.movil.core.datos.di.DespachadorIo
import com.pikafit.movil.core.datos.remoto.api.ClinicasApi
import com.pikafit.movil.core.datos.remoto.dto.PeticionEscaneo
import com.pikafit.movil.core.datos.remoto.mapeador.aDominio
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.Atencion
import com.pikafit.movil.core.dominio.modelo.ClinicasCercanas
import com.pikafit.movil.core.dominio.modelo.ComoLlegar
import com.pikafit.movil.core.dominio.modelo.DetalleClinica
import com.pikafit.movil.core.dominio.modelo.Punto
import com.pikafit.movil.core.dominio.repositorio.ClinicasRepositorio
import com.pikafit.movil.core.red.Llamada
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import javax.inject.Inject

internal class ClinicasRepositorioImpl @Inject constructor(
    private val api: ClinicasApi,
    private val llamada: Llamada,
    @param:DespachadorIo private val io: CoroutineDispatcher,
) : ClinicasRepositorio {

    override suspend fun cercanas(punto: Punto?, buscar: String, conServicio: Boolean): Resultado<ClinicasCercanas> =
        withContext(io) {
            llamada {
                api.cercanas(
                    latitud = punto?.latitud,
                    longitud = punto?.longitud,
                    buscar = buscar.trim().ifBlank { null },
                    conServicio = if (conServicio) true else null,
                ).aDominio()
            }
        }

    override suspend fun detalle(identificador: String, punto: Punto?): Resultado<DetalleClinica> = withContext(io) {
        llamada { api.detalle(identificador, punto?.latitud, punto?.longitud).aDominio() }
    }

    override suspend fun comoLlegar(identificador: String, punto: Punto?): Resultado<ComoLlegar> = withContext(io) {
        llamada { api.comoLlegar(identificador, punto?.latitud, punto?.longitud).aDominio() }
    }

    override suspend fun pedirAtencion(identificador: String): Resultado<Atencion> = withContext(io) {
        llamada { api.pedirAtencion(identificador).aDominio() }
    }

    override suspend fun atencionActual(punto: Punto?): Resultado<Atencion?> = withContext(io) {
        llamada {
            val respuesta = api.atencionActual(punto?.latitud, punto?.longitud)
            if (!respuesta.isSuccessful) throw HttpException(respuesta)
            // 204: hoy no tiene una atención pendiente
            respuesta.body()?.aDominio()
        }
    }

    override suspend fun escanearQr(qr: String): Resultado<Atencion> = withContext(io) {
        llamada { api.escanearQr(PeticionEscaneo(qr.trim())).aDominio() }
    }

    override suspend fun cancelarAtencion(): Resultado<Unit> = withContext(io) {
        llamada { api.cancelarAtencion() }
    }
}
