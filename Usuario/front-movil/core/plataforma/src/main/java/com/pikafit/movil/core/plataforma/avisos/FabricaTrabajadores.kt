package com.pikafit.movil.core.plataforma.avisos

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import com.pikafit.movil.core.dominio.repositorio.AvisosRepositorio

/** Crea los trabajos en segundo plano con sus dependencias inyectadas (WorkManager no sabe crearlos solo). */
class FabricaTrabajadores(private val avisos: AvisosRepositorio) : WorkerFactory() {

    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? = when (workerClassName) {
        RevisarComunicadosWorker::class.java.name -> RevisarComunicadosWorker(appContext, workerParameters, avisos)
        else -> null
    }
}
