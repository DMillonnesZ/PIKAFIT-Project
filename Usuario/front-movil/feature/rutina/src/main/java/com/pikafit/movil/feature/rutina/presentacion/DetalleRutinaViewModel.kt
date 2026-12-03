package com.pikafit.movil.feature.rutina.presentacion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.repositorio.RutinasRepositorio
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Detalle de una rutina del gimnasio: cada ejercicio con su máquina, series, repeticiones y descanso. */
@HiltViewModel(assistedFactory = DetalleRutinaViewModelFactory::class)
class DetalleRutinaViewModel @AssistedInject constructor(
    rutinas: RutinasRepositorio,
    @Assisted codigo: String,
) : ViewModel() {

    private val _estado = MutableStateFlow(DetalleRutinaEstado())
    val estado: StateFlow<DetalleRutinaEstado> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            _estado.value = when (val resultado = rutinas.detalle(codigo)) {
                is Resultado.Exito -> DetalleRutinaEstado(rutina = resultado.valor)
                is Resultado.Fallo -> DetalleRutinaEstado(error = resultado.error.mensaje)
            }
        }
    }
}
