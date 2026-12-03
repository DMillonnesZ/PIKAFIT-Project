package com.pikafit.movil.feature.acceso.presentacion.iniciarsesion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio

/** Crea el ViewModel con el repositorio compartido inyectado (el ViewModel no crea sus dependencias). */
class IniciarSesionViewModelFactory(private val sesion: SesionRepositorio) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(IniciarSesionViewModel::class.java)) { "ViewModel no soportado: $modelClass" }
        @Suppress("UNCHECKED_CAST")
        return IniciarSesionViewModel(sesion) as T
    }
}
