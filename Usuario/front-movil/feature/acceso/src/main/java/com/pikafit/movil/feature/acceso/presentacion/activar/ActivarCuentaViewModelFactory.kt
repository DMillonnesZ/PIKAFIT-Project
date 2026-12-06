package com.pikafit.movil.feature.acceso.presentacion.activar

import dagger.assisted.AssistedFactory

/**
 * Factoría del ViewModel (asistida): Hilt pone los repositorios y la navegación entrega
 * el correo con el que se llegó.
 * Uso: hiltViewModel<ActivarCuentaViewModel, ActivarCuentaViewModelFactory> { it.crear(…) }.
 */
@AssistedFactory
interface ActivarCuentaViewModelFactory {
    fun crear(correoInicial: String): ActivarCuentaViewModel
}
