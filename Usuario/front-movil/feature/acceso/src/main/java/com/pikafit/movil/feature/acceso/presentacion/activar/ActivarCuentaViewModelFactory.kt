package com.pikafit.movil.feature.acceso.presentacion.activar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.pikafit.movil.core.dominio.repositorio.CuentaRepositorio

class ActivarCuentaViewModelFactory(
    private val cuenta: CuentaRepositorio,
    private val correoInicial: String,
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ActivarCuentaViewModel::class.java)) { "ViewModel no soportado: $modelClass" }
        @Suppress("UNCHECKED_CAST")
        return ActivarCuentaViewModel(cuenta, correoInicial) as T
    }
}
