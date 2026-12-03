package com.pikafit.movil.core.red

/**
 * Dónde viven los tokens de la sesión. Lo implementa el módulo de almacenamiento (cifrado); la red solo conoce este
 * contrato. Es síncrono porque lo leen los interceptores de OkHttp, que ya corren fuera del hilo principal.
 */
interface FuenteTokens {
    val acceso: String?
    val renovacion: String?

    fun guardar(acceso: String, renovacion: String)

    fun limpiar()
}
