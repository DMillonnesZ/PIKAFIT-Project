package com.pikafit.movil.feature.acceso.presentacion.recuperar

import dagger.assisted.AssistedFactory

/**
 * Factoría del ViewModel (asistida): Hilt pone los repositorios y la navegación entrega
 * el correo que ya escribió en el flujo.
 * Uso: hiltViewModel<RecuperarAccesoViewModel, RecuperarAccesoViewModelFactory> { it.crear(…) }.
 */
@AssistedFactory
interface RecuperarAccesoViewModelFactory {
    fun crear(correoInicial: String): RecuperarAccesoViewModel
}
