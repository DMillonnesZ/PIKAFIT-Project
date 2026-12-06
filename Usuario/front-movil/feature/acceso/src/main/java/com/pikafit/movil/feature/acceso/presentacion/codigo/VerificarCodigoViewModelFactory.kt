package com.pikafit.movil.feature.acceso.presentacion.codigo

import dagger.assisted.AssistedFactory

/**
 * Factoría del ViewModel (asistida): Hilt pone los repositorios y la navegación entrega
 * el correo al que se envió el código (lo guarda el flujo).
 * Uso: hiltViewModel<VerificarCodigoViewModel, VerificarCodigoViewModelFactory> { it.crear(…) }.
 */
@AssistedFactory
interface VerificarCodigoViewModelFactory {
    fun crear(correo: String): VerificarCodigoViewModel
}
