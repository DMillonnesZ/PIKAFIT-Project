package com.pikafit.movil.core.dominio.plataforma

import com.pikafit.movil.core.dominio.modelo.Punto
import kotlinx.coroutines.flow.Flow

/**
 * La ubicación del socio en tiempo real (la implementa la plataforma con el GPS). Si no dio el permiso, el flujo
 * termina sin emitir: las distancias se miden desde su sede.
 */
interface Ubicacion {
    fun actualizaciones(): Flow<Punto>
}
