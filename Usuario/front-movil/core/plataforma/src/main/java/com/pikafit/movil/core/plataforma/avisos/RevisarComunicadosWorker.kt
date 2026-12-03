package com.pikafit.movil.core.plataforma.avisos

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.repositorio.AvisosRepositorio

/**
 * Pide los comunicados con "Avisar al celular" publicados desde la última revisión y muestra cada uno como
 * notificación. Sin sesión guardada no hace nada. El repositorio llega inyectado por FabricaTrabajadores.
 */
class RevisarComunicadosWorker(
    contexto: Context,
    parametros: WorkerParameters,
    private val avisos: AvisosRepositorio,
) : CoroutineWorker(contexto, parametros) {

    override suspend fun doWork(): Result = when (val resultado = avisos.nuevos()) {
        is Resultado.Exito -> {
            resultado.valor.forEach { NotificadorAvisos.mostrar(applicationContext, it) }
            Result.success()
        }
        // Sin conexión o el back caído: Android lo reintenta más tarde; cualquier otro error espera a la siguiente vuelta
        is Resultado.Fallo ->
            if (resultado.error.sinRespuesta || resultado.error.deServidor) Result.retry() else Result.success()
    }
}
