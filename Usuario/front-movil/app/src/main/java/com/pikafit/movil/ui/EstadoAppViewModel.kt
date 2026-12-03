package com.pikafit.movil.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pikafit.movil.core.dominio.modelo.EstadoSesion
import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Estado de la app entera: si hay sesión decide qué grafo se muestra. Al abrir, recupera la sesión guardada. */
class EstadoAppViewModel(private val sesion: SesionRepositorio) : ViewModel() {

    val estado: StateFlow<EstadoSesion> = sesion.estado

    init {
        reintentar()
    }

    fun reintentar() {
        viewModelScope.launch { sesion.recuperar() }
    }
}
