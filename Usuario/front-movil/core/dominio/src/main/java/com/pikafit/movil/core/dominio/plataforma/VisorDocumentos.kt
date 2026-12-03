package com.pikafit.movil.core.dominio.plataforma

/**
 * Abre un documento en la app del celular que sepa mostrarlo (un PDF en el visor de PDF). El ViewModel le pasa el
 * contenido; la plataforma lo guarda donde haga falta y lanza el visor.
 */
interface VisorDocumentos {
    /** false si no hay ninguna app que lo abra. */
    suspend fun abrir(nombre: String, tipo: String, contenido: ByteArray): Boolean
}
