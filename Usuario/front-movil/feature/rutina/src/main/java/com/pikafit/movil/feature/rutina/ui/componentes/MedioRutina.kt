package com.pikafit.movil.feature.rutina.ui.componentes

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.pikafit.movil.core.dominio.modelo.Medio
import com.pikafit.movil.core.dominio.modelo.TipoMedio
import com.pikafit.movil.core.ui.tema.Colores

/**
 * Foto, GIF o video de una rutina o un ejercicio. Los videos se reproducen solos, sin sonido y en bucle (reproducir);
 * en las tarjetas de la lista se ve su primera imagen. Sin medio o si no carga, el respaldo.
 */
@Composable
fun MedioRutina(
    medio: Medio?,
    descripcion: String?,
    modifier: Modifier = Modifier,
    reproducir: Boolean = false,
    respaldo: @Composable () -> Unit,
) {
    var fallo by remember(medio) { mutableStateOf(false) }
    Box(contentAlignment = Alignment.Center, modifier = modifier.background(Colores.SuperficieHover)) {
        when {
            medio == null || fallo -> respaldo()
            medio.tipo == TipoMedio.Video && reproducir -> Video(medio.url, Modifier.fillMaxSize())
            // Foto o GIF (animado); de un video, su primera imagen
            else -> AsyncImage(
                model = medio.url,
                contentDescription = descripcion,
                contentScale = ContentScale.Crop,
                onError = { fallo = true },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@OptIn(UnstableApi::class) // ajustes de PlayerView: recorte y fondo
@Composable
private fun Video(url: String, modifier: Modifier) {
    val contexto = LocalContext.current
    val ciclo = LocalLifecycleOwner.current
    val reproductor = remember(url) {
        ExoPlayer.Builder(contexto).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            playWhenReady = true
            prepare()
        }
    }
    // En pausa con la app en segundo plano; se libera al cerrarse
    DisposableEffect(reproductor, ciclo) {
        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_PAUSE -> reproductor.pause()
                Lifecycle.Event.ON_RESUME -> reproductor.play()
                else -> Unit
            }
        }
        ciclo.lifecycle.addObserver(observador)
        onDispose {
            ciclo.lifecycle.removeObserver(observador)
            reproductor.release()
        }
    }
    AndroidView(
        factory = { vista ->
            PlayerView(vista).apply {
                player = reproductor
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
            }
        },
        modifier = modifier,
    )
}
