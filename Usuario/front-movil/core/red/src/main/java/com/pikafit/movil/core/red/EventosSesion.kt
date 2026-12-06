package com.pikafit.movil.core.red

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Avisos de la red a la sesión: el token ya no se pudo renovar (vuelve al login) o el back cerró el espacio del socio
 * porque su chequeo dejó de estar completo (vuelve a las clínicas).
 */
@Singleton
class EventosSesion @Inject constructor() {

    private val _vencida = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val vencida: SharedFlow<Unit> = _vencida.asSharedFlow()

    private val _chequeoPendiente = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val chequeoPendiente: SharedFlow<Unit> = _chequeoPendiente.asSharedFlow()

    internal fun sesionVencida() {
        _vencida.tryEmit(Unit)
    }

    internal fun chequeoPendiente() {
        _chequeoPendiente.tryEmit(Unit)
    }
}
