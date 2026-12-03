package com.pikafit.movil.feature.clinicas.presentacion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio

class ClinicasViewModelFactory(private val sesion: SesionRepositorio) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ClinicasViewModel::class.java)) { "ViewModel no soportado: $modelClass" }
        @Suppress("UNCHECKED_CAST")
        return ClinicasViewModel(sesion) as T
    }
}
