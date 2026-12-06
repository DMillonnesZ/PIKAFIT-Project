package com.pikafit.movil.core.plataforma.avisos

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.annotation.StringRes
import com.pikafit.movil.core.plataforma.R

/**
 * Un canal de notificaciones por tipo de comunicado (los mismos tipos del panel): el socio elige en Ajustes cuáles
 * recibir y cómo (sonido, vibración). Avisos y Mantenimiento suenan y se asoman en la pantalla; Promociones y
 * Eventos llegan sin interrumpir.
 */
object CanalesAvisos {

    enum class Canal(
        val id: String,
        @param:StringRes val nombre: Int,
        @param:StringRes val descripcion: Int,
        val importancia: Int,
    ) {
        AVISO("aviso", R.string.canal_aviso, R.string.canal_aviso_descripcion, NotificationManager.IMPORTANCE_HIGH),
        PROMOCION(
            "promocion", R.string.canal_promocion, R.string.canal_promocion_descripcion,
            NotificationManager.IMPORTANCE_DEFAULT,
        ),
        EVENTO(
            "evento", R.string.canal_evento, R.string.canal_evento_descripcion,
            NotificationManager.IMPORTANCE_DEFAULT,
        ),
        MANTENIMIENTO(
            "mantenimiento", R.string.canal_mantenimiento, R.string.canal_mantenimiento_descripcion,
            NotificationManager.IMPORTANCE_HIGH,
        ),
    }

    /** Se puede llamar cada vez que abre la app: Android solo crea los que faltan. */
    fun crear(contexto: Context) {
        val canales = Canal.entries.map { canal ->
            NotificationChannel(canal.id, contexto.getString(canal.nombre), canal.importancia).apply {
                description = contexto.getString(canal.descripcion)
            }
        }
        contexto.getSystemService(NotificationManager::class.java).createNotificationChannels(canales)
    }

    /** Canal del tipo del comunicado; uno desconocido va a Avisos. */
    fun idDe(tipo: String?): String = Canal.entries.firstOrNull { it.id == tipo }?.id ?: Canal.AVISO.id
}
