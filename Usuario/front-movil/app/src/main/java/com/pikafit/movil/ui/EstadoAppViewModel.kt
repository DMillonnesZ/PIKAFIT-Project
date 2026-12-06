package com.pikafit.movil.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pikafit.movil.core.dominio.modelo.EstadoSesion
import com.pikafit.movil.core.dominio.repositorio.ComunicadosRepositorio
import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Estado de la app entera: si hay sesión decide qué grafo se muestra. Al abrir, recupera la sesión guardada. Cierra
 * la sesión desde la barra superior, que es de toda la app, y cuenta los comunicados sin ver para la barra de abajo.
 */
@HiltViewModel
class EstadoAppViewModel @Inject constructor(
    private val sesion: SesionRepositorio,
    private val comunicados: ComunicadosRepositorio,
) : ViewModel() {

    val estado: StateFlow<EstadoSesion> = sesion.estado

    /**
     * Comunicados sin ver (el número sobre la campana): en su espacio se vuelven a contar cada minuto mientras la app
     * está a la vista, como en la web.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val noLeidos: StateFlow<Int> = sesion.estado
        .map { (it as? EstadoSesion.Conectado)?.socio?.chequeoCompleto == true }
        .distinctUntilChanged()
        .flatMapLatest { enEspacio ->
            if (!enEspacio) {
                flowOf(0)
            } else {
                channelFlow {
                    launch { comunicados.noLeidos.collect { send(it) } }
                    while (true) {
                        comunicados.contar()
                        delay(INTERVALO_NO_LEIDOS)
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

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

    private companion object {
        const val INTERVALO_NO_LEIDOS = 60_000L
    }
}
