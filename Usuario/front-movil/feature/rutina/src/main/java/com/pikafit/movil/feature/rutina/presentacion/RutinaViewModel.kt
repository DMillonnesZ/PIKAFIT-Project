package com.pikafit.movil.feature.rutina.presentacion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.Objetivo
import com.pikafit.movil.core.dominio.repositorio.RutinasRepositorio
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Rutina de hoy: la IA lee los resultados médicos del socio y le recomienda rutinas del catálogo del gimnasio, cada una
 * con su motivo. Las que podrían afectar su salud el back ya no las envía. El análisis lo hace y lo guarda el back.
 */
@HiltViewModel
class RutinaViewModel @Inject constructor(
    private val rutinas: RutinasRepositorio,
) : ViewModel() {

    private val _estado = MutableStateFlow(RutinaEstado())
    val estado: StateFlow<RutinaEstado> = _estado.asStateFlow()

    init {
        cargar()
    }

    /** El análisis y el catálogo se piden a la vez. */
    fun cargar() {
        _estado.update { it.copy(error = null) }
        viewModelScope.launch {
            when (val resultado = rutinas.recomendacion()) {
                is Resultado.Exito -> _estado.update {
                    it.copy(recomendacion = resultado.valor, objetivo = resultado.valor.objetivo)
                }
                is Resultado.Fallo -> _estado.update { it.copy(error = resultado.error.mensaje) }
            }
        }
        viewModelScope.launch { cargarCatalogo() }
    }

    /** Tocar el objetivo elegido lo quita (la IA elige). */
    fun elegirObjetivo(objetivo: Objetivo) = _estado.update {
        it.copy(objetivo = if (it.objetivo == objetivo) null else objetivo)
    }

    fun filtrar(objetivo: Objetivo?) = _estado.update { it.copy(filtro = objetivo) }

    fun analizar() {
        if (_estado.value.analizando) return
        _estado.update { it.copy(analizando = true, error = null) }
        viewModelScope.launch {
            when (val resultado = rutinas.analizar(_estado.value.objetivo)) {
                is Resultado.Exito -> {
                    _estado.update { it.copy(recomendacion = resultado.valor) }
                    // El catálogo se vuelve a marcar con el análisis nuevo
                    cargarCatalogo()
                }
                is Resultado.Fallo -> _estado.update { it.copy(error = resultado.error.mensaje) }
            }
            _estado.update { it.copy(analizando = false) }
        }
    }

    fun abrir(codigo: String) = _estado.update { it.copy(abierta = codigo) }

    fun cerrar() = _estado.update { it.copy(abierta = null) }

    private suspend fun cargarCatalogo() {
        when (val resultado = rutinas.catalogo()) {
            is Resultado.Exito -> _estado.update { it.copy(catalogo = resultado.valor) }
            is Resultado.Fallo -> _estado.update { it.copy(error = it.error ?: resultado.error.mensaje) }
        }
    }
}
