package com.pikafit.movil

import android.app.Application
import android.os.Build
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.video.VideoFrameDecoder
import com.pikafit.movil.core.plataforma.avisos.CanalesAvisos
import com.pikafit.movil.core.plataforma.avisos.ProgramadorAvisos
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Arranque de la app: Hilt arma el grafo de dependencias, se crean los canales de notificaciones y se programa la
 * revisión periódica de comunicados. WorkManager crea sus trabajos con la fábrica de Hilt (dependencias inyectadas).
 * Coil carga también los GIF (animados) y la primera imagen de los videos de las rutinas.
 */
@HiltAndroidApp
class PikaFitApp : Application(), Configuration.Provider, SingletonImageLoader.Factory {

    @Inject
    lateinit var fabricaTrabajos: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(fabricaTrabajos).build()

    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .components {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) add(AnimatedImageDecoder.Factory()) else add(GifDecoder.Factory())
            add(VideoFrameDecoder.Factory())
        }
        .build()

    override fun onCreate() {
        super.onCreate()
        CanalesAvisos.crear(this)
        ProgramadorAvisos.programar(this)
    }
}
