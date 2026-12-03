package com.pikafit.movil.core.plataforma.avisos

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** Revisa los comunicados nuevos cada 15 minutos (lo mínimo que permite Android), con internet y la app cerrada. */
object ProgramadorAvisos {

    private const val NOMBRE = "revisar_avisos"

    /** Nombre del trabajo de la versión anterior (otra clase): se cancela para que no quede colgado. */
    private const val NOMBRE_ANTERIOR = "revisar_comunicados"

    fun programar(contexto: Context) {
        val trabajos = WorkManager.getInstance(contexto)
        trabajos.cancelUniqueWork(NOMBRE_ANTERIOR)
        val revision = PeriodicWorkRequestBuilder<RevisarComunicadosWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        trabajos.enqueueUniquePeriodicWork(NOMBRE, ExistingPeriodicWorkPolicy.KEEP, revision)
    }
}
