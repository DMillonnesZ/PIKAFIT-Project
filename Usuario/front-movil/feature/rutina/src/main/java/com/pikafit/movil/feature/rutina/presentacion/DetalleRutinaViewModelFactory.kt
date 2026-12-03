package com.pikafit.movil.feature.rutina.presentacion

import dagger.assisted.AssistedFactory

/**
 * Factoría del ViewModel (asistida): Hilt pone el repositorio y la pantalla entrega el código de la rutina abierta.
 * Uso: hiltViewModel<DetalleRutinaViewModel, DetalleRutinaViewModelFactory>(key = codigo) { it.crear(codigo) }.
 */
@AssistedFactory
interface DetalleRutinaViewModelFactory {
    fun crear(codigo: String): DetalleRutinaViewModel
}
