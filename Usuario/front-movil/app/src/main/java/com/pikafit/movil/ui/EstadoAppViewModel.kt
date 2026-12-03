package com.pikafit.movil.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pikafit.movil.core.dominio.modelo.EstadoSesion
import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Estado de la app entera: si hay sesión decide qué grafo se muestra. Al abrir, recupera la sesión guardada. Cierra
 * la sesión desde la barra superior, que es de toda la app.
 */
@HiltViewModel
class EstadoAppViewModel @Inject constructor(private val sesion: SesionRepositorio) : ViewModel() {

    val estado: StateFlow<EstadoSesion> = sesion.estado

    private val _saliendo = MutableStateFlow(false)
    /** Cerrando la sesión: el botón de apagar muestra el círculo y no se puede volver a pulsar. */
    val saliendo: StateFlow<Boolean> = _saliendo.asStateFlow()

    init {
        reintentar()
    }

    fun reintentar() {
        viewModelScope.launch { sesion.recuperar() }
    }

    /** Al cerrarse, la navegación vuelve al login por sí sola. */
    fun cerrarSesion() {
        if (_saliendo.value) return
        _saliendo.value = true
        viewModelScope.launch {
            try {
                sesion.cerrarSesion()
            } finally {
                _saliendo.value = false
            }
        }
    }
}
