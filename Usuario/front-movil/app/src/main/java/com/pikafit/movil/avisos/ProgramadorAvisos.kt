package com.pikafit.movil.avisos

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** Revisa los comunicados nuevos cada 15 minutos (lo mínimo que permite Android), con internet y la app cerrada. */
object ProgramadorAvisos {

    private const val NOMBRE = "revisar_comunicados"

    fun programar(contexto: Context) {
        val revision = PeriodicWorkRequestBuilder<RevisarComunicadosWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(contexto).enqueueUniquePeriodicWork(NOMBRE, ExistingPeriodicWorkPolicy.KEEP, revision)
    }
}
