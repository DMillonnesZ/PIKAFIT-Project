package com.pikafit.movil.core.plataforma.avisos

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.pikafit.movil.core.dominio.modelo.Aviso
import com.pikafit.movil.core.plataforma.R

/** Muestra un comunicado como notificación del sistema, en el canal de su tipo. Tocarla abre ese comunicado. */
internal object NotificadorAvisos {

    fun mostrar(contexto: Context, aviso: Aviso) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return // el socio no dio el permiso de notificaciones
        }
        val numero = aviso.identificador.ifBlank { aviso.titulo }.hashCode()
        // Abre la app (sin depender del módulo app) y le dice qué comunicado mostrar
        val abrir = contexto.packageManager.getLaunchIntentForPackage(contexto.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            ?.apply { if (aviso.identificador.isNotBlank()) putExtra(AperturaAviso.EXTRA_COMUNICADO, aviso.identificador) }
            ?.let { abrirApp ->
                PendingIntent.getActivity(
                    contexto, numero, abrirApp, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            }
        val texto = if (aviso.tipoTexto.isBlank()) aviso.mensaje else "${aviso.tipoTexto} · ${aviso.mensaje}"
        val notificacion = NotificationCompat.Builder(contexto, CanalesAvisos.idDe(aviso.tipo))
            .setSmallIcon(R.drawable.ic_aviso)
            .setColor(ContextCompat.getColor(contexto, R.color.pikafit_amarillo))
            .setContentTitle(aviso.titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setAutoCancel(true)
            .setContentIntent(abrir)
            .build()
        NotificationManagerCompat.from(contexto).notify(numero, notificacion)
    }
}
