package com.pikafit.movil.core.plataforma.ubicacion

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.pikafit.movil.core.dominio.modelo.Punto
import com.pikafit.movil.core.dominio.plataforma.Ubicacion
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import javax.inject.Inject

/**
 * Ubicación con el proveedor fusionado de Google: una lectura cada 10 s o al moverse 10 m, con precisión equilibrada
 * (gasta poca batería). Se detiene sola cuando la pantalla deja de escucharla.
 */
internal class UbicacionFusionada @Inject constructor(
    @ApplicationContext private val contexto: Context,
) : Ubicacion {

    private val cliente = LocationServices.getFusedLocationProviderClient(contexto)

    @SuppressLint("MissingPermission") // se comprueba en tienePermiso()
    override fun actualizaciones(): Flow<Punto> {
        if (!tienePermiso()) return emptyFlow()
        return callbackFlow {
            val oyente = object : LocationCallback() {
                override fun onLocationResult(resultado: LocationResult) {
                    resultado.lastLocation?.let { trySend(Punto(it.latitude, it.longitude)) }
                }
            }
            val peticion = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, INTERVALO_MS)
                .setMinUpdateDistanceMeters(DISTANCIA_MINIMA_M)
                .build()
            // La última conocida llega al instante y la actual en uno o dos segundos: no espera la primera actualización
            cliente.lastLocation.addOnSuccessListener { ultima ->
                ultima?.let { trySend(Punto(it.latitude, it.longitude)) }
            }
            cliente.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null).addOnSuccessListener { actual ->
                actual?.let { trySend(Punto(it.latitude, it.longitude)) }
            }
            cliente.requestLocationUpdates(peticion, oyente, Looper.getMainLooper())
            awaitClose { cliente.removeLocationUpdates(oyente) }
        }
    }

    private fun tienePermiso(): Boolean = listOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    ).any { ContextCompat.checkSelfPermission(contexto, it) == PackageManager.PERMISSION_GRANTED }

    private companion object {
        const val INTERVALO_MS = 10_000L
        const val DISTANCIA_MINIMA_M = 10f
    }
}
