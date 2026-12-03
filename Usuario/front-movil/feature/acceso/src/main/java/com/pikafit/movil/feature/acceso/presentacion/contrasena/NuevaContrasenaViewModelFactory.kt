package com.pikafit.movil.feature.acceso.presentacion.contrasena

import com.pikafit.movil.feature.acceso.presentacion.flujo.ModoFlujo
import dagger.assisted.AssistedFactory

/**
 * Factoría del ViewModel (asistida): Hilt pone los repositorios y la navegación entrega
 * el modo del flujo y la autorización del paso del código (solo en memoria).
 * Uso: hiltViewModel<NuevaContrasenaViewModel, NuevaContrasenaViewModelFactory> { it.crear(…) }.
 */
@AssistedFactory
interface NuevaContrasenaViewModelFactory {
    fun crear(modo: ModoFlujo, autorizacion: String): NuevaContrasenaViewModel
}
