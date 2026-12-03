package com.pikafit.movil.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio

class EstadoAppViewModelFactory(private val sesion: SesionRepositorio) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(EstadoAppViewModel::class.java)) { "ViewModel no soportado: $modelClass" }
        @Suppress("UNCHECKED_CAST")
        return EstadoAppViewModel(sesion) as T
    }
}
