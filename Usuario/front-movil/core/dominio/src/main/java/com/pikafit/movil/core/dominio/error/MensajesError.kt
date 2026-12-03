package com.pikafit.movil.core.dominio.error

/**
 * Textos propios de la app, iguales a los de la web. Se usan cuando el back no responde y en los errores 5xx, para no
 * mostrar nunca un detalle técnico. En los 4xx se muestra el mensaje del back, que ya viene pensado para el socio.
 */
object MensajesError {

    private const val POR_DEFECTO = "Ocurrió un error inesperado. Intenta de nuevo en unos minutos."

    private val MENSAJES = mapOf(
        CodigosError.SIN_CONEXION to "No pudimos comunicarnos con el servidor. Revisa tu internet e inténtalo de nuevo.",
        CodigosError.TIEMPO_AGOTADO to "El servidor tardó demasiado en responder. Inténtalo de nuevo.",
        "ERROR_INTERNO" to "Tuvimos un problema al procesar tu solicitud. Intenta de nuevo en unos minutos.",
        "SERVICIO_NO_DISPONIBLE" to "El servicio no está disponible en este momento. Vuelve a intentarlo en unos minutos.",
        CodigosError.DEMASIADAS_SOLICITUDES to "Has realizado demasiadas solicitudes. Espera un momento e inténtalo de nuevo.",
        CodigosError.SESION_INVALIDA to "Tu sesión venció. Inicia sesión de nuevo.",
    )

    fun de(codigo: String): String = MENSAJES[codigo] ?: POR_DEFECTO
}
