package com.pikafit.movil.feature.acceso.presentacion.contrasena

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.pikafit.movil.core.dominio.repositorio.CuentaRepositorio
import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio
import com.pikafit.movil.feature.acceso.presentacion.flujo.ModoFlujo

/** @param autorizacion la que entregó el paso del código (solo en memoria) */
class NuevaContrasenaViewModelFactory(
    private val cuenta: CuentaRepositorio,
    private val sesion: SesionRepositorio,
    private val modo: ModoFlujo,
    private val autorizacion: String,
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(NuevaContrasenaViewModel::class.java)) { "ViewModel no soportado: $modelClass" }
        @Suppress("UNCHECKED_CAST")
        return NuevaContrasenaViewModel(cuenta, sesion, modo, autorizacion) as T
    }
}
