package com.pikafit.movil.core.plataforma.ubicacion

import android.content.Context
import android.content.IntentSender
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.pikafit.movil.core.ui.plataforma.ActivadorUbicacion
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume

/** Revisa con Google Play si la ubicación del celular está encendida; si no, devuelve su aviso para encenderla. */
internal class ActivadorUbicacionGoogle @Inject constructor() : ActivadorUbicacion {

    override suspend fun pedidoParaEncender(contexto: Context): IntentSender? = suspendCancellableCoroutine { continuacion ->
        val pedido = LocationSettingsRequest.Builder()
            .addLocationRequest(LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, INTERVALO_MS).build())
            .setAlwaysShow(true)
            .build()
        LocationServices.getSettingsClient(contexto)
            .checkLocationSettings(pedido)
            .addOnSuccessListener { if (continuacion.isActive) continuacion.resume(null) }
            .addOnFailureListener { error ->
                if (continuacion.isActive) continuacion.resume((error as? ResolvableApiException)?.resolution?.intentSender)
            }
    }

    private companion object {
        const val INTERVALO_MS = 10_000L
    }
}
