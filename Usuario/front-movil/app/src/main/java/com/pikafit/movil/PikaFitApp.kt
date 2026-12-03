package com.pikafit.movil

import android.app.Application
import androidx.work.Configuration
import com.pikafit.movil.core.plataforma.avisos.CanalesAvisos
import com.pikafit.movil.core.plataforma.avisos.FabricaTrabajadores
import com.pikafit.movil.core.plataforma.avisos.ProgramadorAvisos
import com.pikafit.movil.di.ContenedorApp

/**
 * Arranque de la app: crea el contenedor de dependencias (una sola vez, la primera vez que se pide), los canales de
 * notificaciones y la revisión periódica de comunicados. WorkManager crea sus trabajos con la FabricaTrabajadores.
 */
class PikaFitApp : Application(), Configuration.Provider {

    val contenedor: ContenedorApp by lazy { ContenedorApp(this) }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(FabricaTrabajadores(contenedor.avisos)).build()

    override fun onCreate() {
        super.onCreate()
        CanalesAvisos.crear(this)
        ProgramadorAvisos.programar(this)
    }
}
