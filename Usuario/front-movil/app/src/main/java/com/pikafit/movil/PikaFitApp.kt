package com.pikafit.movil

import android.app.Application
import com.pikafit.movil.avisos.CanalesAvisos
import com.pikafit.movil.avisos.ProgramadorAvisos

/** Arranque de la app: los canales de notificaciones y la revisión periódica de comunicados. */
class PikaFitApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CanalesAvisos.crear(this)
        ProgramadorAvisos.programar(this)
    }
}
