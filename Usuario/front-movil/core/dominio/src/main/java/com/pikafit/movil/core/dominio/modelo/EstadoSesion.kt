package com.pikafit.movil.core.dominio.modelo

import com.pikafit.movil.core.dominio.error.ErrorDominio

/** En qué está la sesión del socio. La navegación decide la pantalla solo con esto. */
sealed interface EstadoSesion {
    /** Hay una sesión guardada y se está comprobando con el back. */
    data object Verificando : EstadoSesion

    /** No se pudo consultar (sin internet o el servidor caído): la sesión puede seguir siendo válida. */
    data class SinRespuesta(val error: ErrorDominio) : EstadoSesion

    /**
     * @param vencida la sesión venció o se cerró en otro dispositivo (se avisa en el login)
     * @param cerrada la cerró con el botón (no se recuerda a dónde iba)
     */
    data class SinSesion(val vencida: Boolean = false, val cerrada: Boolean = false) : EstadoSesion

    data class Conectado(val socio: Socio) : EstadoSesion
}
