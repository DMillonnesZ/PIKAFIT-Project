package com.pikafit.movil

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.pikafit.movil.core.plataforma.avisos.CanalesAvisos
import com.pikafit.movil.core.plataforma.avisos.ProgramadorAvisos
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Arranque de la app: Hilt arma el grafo de dependencias, se crean los canales de notificaciones y se programa la
 * revisión periódica de comunicados. WorkManager crea sus trabajos con la fábrica de Hilt (dependencias inyectadas).
 */
@HiltAndroidApp
class PikaFitApp : Application(), Configuration.Provider {

    @Inject
    lateinit var fabricaTrabajos: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(fabricaTrabajos).build()

    override fun onCreate() {
        super.onCreate()
        CanalesAvisos.crear(this)
        ProgramadorAvisos.programar(this)
    }
}
