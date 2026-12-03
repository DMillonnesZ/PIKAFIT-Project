package com.pikafit.movil.avisos

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.pikafit.movil.MainActivity
import com.pikafit.movil.R

/** Muestra un comunicado como notificación del sistema, en el canal de su tipo. Tocarla abre la app. */
object NotificadorAvisos {

    fun mostrar(
        contexto: Context,
        titulo: String,
        mensaje: String,
        tipo: String,
        tipoTexto: String,
        identificador: String,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return // el socio no dio el permiso de notificaciones
        }
        val numero = identificador.ifBlank { titulo }.hashCode()
        val abrir = PendingIntent.getActivity(
            contexto,
            numero,
            Intent(contexto, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val texto = if (tipoTexto.isBlank()) mensaje else "$tipoTexto · $mensaje"
        val notificacion = NotificationCompat.Builder(contexto, CanalesAvisos.idDe(tipo))
            .setSmallIcon(R.drawable.ic_aviso)
            .setColor(ContextCompat.getColor(contexto, R.color.pikafit_amarillo))
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setAutoCancel(true)
            .setContentIntent(abrir)
            .build()
        NotificationManagerCompat.from(contexto).notify(numero, notificacion)
    }
}
