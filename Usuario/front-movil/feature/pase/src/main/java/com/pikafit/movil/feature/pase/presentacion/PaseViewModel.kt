package com.pikafit.movil.feature.pase.presentacion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.repositorio.PaseRepositorio
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Mi pase: el QR de un solo uso que el lector de la sede lee para registrar la asistencia. Dura un minuto: al vencer
 * se pide otro solo. Con la app en segundo plano no se pide ninguno (vigilar corre solo con la pantalla a la vista).
 */
@HiltViewModel
class PaseViewModel @Inject constructor(
    private val pases: PaseRepositorio,
) : ViewModel() {

    private val _estado = MutableStateFlow(PaseEstado())
    val estado: StateFlow<PaseEstado> = _estado.asStateFlow()

    /** Cuenta regresiva: al llegar a 0 (o al volver a la pantalla con el pase vencido) se pide otro. */
    suspend fun vigilar() {
        while (true) {
            val quedan = restantes()
            _estado.update { it.copy(restantes = quedan) }
            if (quedan == 0 && !_estado.value.renovando) pedir()
            delay(TICK_MS)
        }
    }

    fun generarOtro() {
        viewModelScope.launch { pedir() }
    }

    private suspend fun pedir() {
        if (_estado.value.renovando) return
        _estado.update { it.copy(renovando = true) }
        when (val resultado = pases.generar()) {
            is Resultado.Exito -> _estado.update { it.copy(pase = resultado.valor, error = null) }
            is Resultado.Fallo -> _estado.update { it.copy(error = resultado.error.mensaje) }
        }
        _estado.update { it.copy(renovando = false, restantes = restantes()) }
        // Si falló, espera un poco antes de que la cuenta vuelva a pedirlo
        if (_estado.value.error != null) delay(REINTENTO_MS)
    }

    private fun restantes(): Int {
        val pase = _estado.value.pase ?: return 0
        return ((pase.expiraEnMs - System.currentTimeMillis()) / MILISEGUNDOS).roundToInt().coerceAtLeast(0)
    }

    private companion object {
        const val TICK_MS = 500L
        const val REINTENTO_MS = 5_000L
        const val MILISEGUNDOS = 1_000f
    }
}
