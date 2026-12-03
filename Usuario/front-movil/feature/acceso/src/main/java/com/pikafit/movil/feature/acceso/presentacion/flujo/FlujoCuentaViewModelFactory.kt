package com.pikafit.movil.feature.acceso.presentacion.flujo

import dagger.assisted.AssistedFactory

/**
 * Factoría del ViewModel (asistida): Hilt pone los repositorios y la navegación entrega
 * el correo con el que se llegó (por ejemplo, desde el aviso "¡Activa tu cuenta!").
 * Uso: hiltViewModel<FlujoCuentaViewModel, FlujoCuentaViewModelFactory> { it.crear(…) }.
 */
@AssistedFactory
interface FlujoCuentaViewModelFactory {
    fun crear(correoInicial: String): FlujoCuentaViewModel
}
