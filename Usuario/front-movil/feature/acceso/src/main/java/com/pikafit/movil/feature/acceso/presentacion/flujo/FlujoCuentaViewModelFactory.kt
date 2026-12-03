package com.pikafit.movil.feature.acceso.presentacion.flujo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

/** @param correoInicial correo con el que se llegó (por ejemplo, desde el aviso "¡Activa tu cuenta!") */
class FlujoCuentaViewModelFactory(private val correoInicial: String) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(FlujoCuentaViewModel::class.java)) { "ViewModel no soportado: $modelClass" }
        @Suppress("UNCHECKED_CAST")
        return FlujoCuentaViewModel(correoInicial) as T
    }
}
