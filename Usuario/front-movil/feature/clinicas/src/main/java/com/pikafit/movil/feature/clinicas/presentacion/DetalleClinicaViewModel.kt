package com.pikafit.movil.feature.clinicas.presentacion

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.Punto
import com.pikafit.movil.core.dominio.plataforma.Ubicacion
import com.pikafit.movil.core.dominio.repositorio.ClinicasRepositorio
import com.pikafit.movil.core.navegacion.Clinica
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Detalle de una clínica: cómo llegar (auto, transporte público o a pie, con las indicaciones), el horario y qué llevar.
 * El identificador sale de la ruta de navegación (SavedStateHandle), sin pasarlo a mano.
 */
@HiltViewModel
class DetalleClinicaViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    private val clinicas: ClinicasRepositorio,
    private val ubicacion: Ubicacion,
) : ViewModel() {

    private val identificador = estadoGuardado.toRoute<Clinica>().identificador

    private val _estado = MutableStateFlow(DetalleClinicaEstado())
    val estado: StateFlow<DetalleClinicaEstado> = _estado.asStateFlow()

    private var punto: Punto? = null

    /**
     * Mientras se ve: espera la ubicación un momento (si no llega, la ruta sale desde la sede), sigue al socio en el
     * mapa y recalcula la ruta al moverse más de 100 m (como la web). El detalle se refresca cada minuto.
     */
    suspend fun vigilar(): Unit = coroutineScope {
        val posiciones = ubicacion.actualizaciones()
        punto = withTimeoutOrNull(ESPERA_UBICACION_MS) { posiciones.firstOrNull() } ?: punto
        _estado.update { it.copy(posicion = punto) }
        launch { cargarRuta() }
        launch {
            posiciones.collect { nueva ->
                _estado.update { it.copy(posicion = nueva) }
                val anterior = punto
                if (anterior == null || metrosEntre(anterior, nueva) > RECALCULAR_RUTA_M) {
                    punto = nueva
                    cargarRuta()
                }
            }
        }
        while (true) {
            cargarDetalle()
            delay(REVISAR_MS)
        }
    }

    fun elegirModo(modo: String) = _estado.update { it.copy(modo = modo) }

    fun reintentarRuta() {
        _estado.update { it.copy(problemaRuta = null) }
        viewModelScope.launch { cargarRuta() }
    }

    private suspend fun cargarDetalle() {
        when (val resultado = clinicas.detalle(identificador, punto)) {
            is Resultado.Exito -> _estado.update { it.copy(detalle = resultado.valor, error = null) }
            is Resultado.Fallo -> _estado.update { it.copy(error = resultado.error.mensaje) }
        }
    }

    private suspend fun cargarRuta() {
        when (val resultado = clinicas.comoLlegar(identificador, punto)) {
            is Resultado.Exito -> _estado.update { it.copy(ruta = resultado.valor, problemaRuta = null) }
            is Resultado.Fallo -> _estado.update { it.copy(ruta = null, problemaRuta = resultado.error.mensaje) }
        }
    }

    private companion object {
        const val ESPERA_UBICACION_MS = 4_000L
        const val REVISAR_MS = 60_000L
        const val RECALCULAR_RUTA_M = 100.0
        const val RADIO_TIERRA_M = 6_371_000.0

        /** Distancia en línea recta (fórmula del haversine). */
        fun metrosEntre(a: Punto, b: Punto): Double {
            val dLat = Math.toRadians(b.latitud - a.latitud)
            val dLon = Math.toRadians(b.longitud - a.longitud)
            val h = sin(dLat / 2).pow(2) + cos(Math.toRadians(a.latitud)) * cos(Math.toRadians(b.latitud)) * sin(dLon / 2).pow(2)
            return 2 * RADIO_TIERRA_M * asin(sqrt(h))
        }
    }
}
