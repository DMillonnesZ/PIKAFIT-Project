package com.pikafit.movil.feature.acceso.presentacion.codigo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.pikafit.movil.core.dominio.repositorio.CuentaRepositorio

/** @param correo al que se envió el código (lo guarda el flujo de la recuperación) */
class VerificarCodigoViewModelFactory(
    private val cuenta: CuentaRepositorio,
    private val correo: String,
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(VerificarCodigoViewModel::class.java)) { "ViewModel no soportado: $modelClass" }
        @Suppress("UNCHECKED_CAST")
        return VerificarCodigoViewModel(cuenta, correo) as T
    }
}
