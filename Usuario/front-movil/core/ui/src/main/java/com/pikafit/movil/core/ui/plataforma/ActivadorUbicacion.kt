package com.pikafit.movil.core.ui.plataforma

import android.Manifest
import android.content.Context
import android.content.IntentSender
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

/**
 * Contrato para encender la ubicación del celular: con el permiso dado pero el GPS apagado no llega ninguna
 * posición. Mostrar el aviso de Android es UI, así que lo usa la pantalla. Lo implementa core:plataforma.
 */
interface ActivadorUbicacion {
    /** null si ya está encendida (o no se puede pedir); si no, lo que abre el aviso de Android para encenderla. */
    suspend fun pedidoParaEncender(contexto: Context): IntentSender?
}

val LocalActivadorUbicacion = staticCompositionLocalOf<ActivadorUbicacion> {
    error("Falta proveer ActivadorUbicacion en la raíz de la app")
}

val PERMISOS_UBICACION = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

fun tienePermisoUbicacion(contexto: Context): Boolean =
    PERMISOS_UBICACION.any { ContextCompat.checkSelfPermission(contexto, it) == PackageManager.PERMISSION_GRANTED }

/**
 * Pide el permiso de ubicación (y los extras, en el mismo aviso: Android muestra uno a la vez) y, si lo da, que
 * encienda la ubicación del celular. Devuelve la acción para llamarla cuando haga falta.
 */
@Composable
fun rememberPedirUbicacion(extras: List<String> = emptyList(), onRespuesta: (concedida: Boolean) -> Unit = {}): () -> Unit {
    val contexto = LocalContext.current
    val activador = LocalActivadorUbicacion.current
    val alcance = rememberCoroutineScope()
    val respuesta by rememberUpdatedState(onRespuesta)
    val encender = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { }
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        val concedida = tienePermisoUbicacion(contexto)
        respuesta(concedida)
        if (concedida) {
            alcance.launch {
                activador.pedidoParaEncender(contexto)?.let { encender.launch(IntentSenderRequest.Builder(it).build()) }
            }
        }
    }
    return remember(extras) { { pedir.launch((PERMISOS_UBICACION + extras).toTypedArray()) } }
}
