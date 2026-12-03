package com.pikafit.movil.core.dominio.error

/**
 * Único error que llega a la UI, venga de un 400, un 500, la falta de internet o un tiempo agotado. Ninguna pantalla
 * conoce Retrofit ni HTTP: solo el código, el mensaje para el socio y los errores de cada campo.
 */
data class ErrorDominio(
    /** 0 si el back no llegó a responder (sin conexión o tiempo agotado). */
    val estado: Int,
    val codigo: String,
    val mensaje: String,
    val errores: Map<String, List<String>> = emptyMap(),
    /** Segundos que pide esperar el back (Retry-After de un 429). */
    val reintentarEn: Int? = null,
) {
    val sinRespuesta: Boolean get() = estado == 0
    val deServidor: Boolean get() = estado >= 500

    /** Primer mensaje de un campo, para mostrarlo debajo del campo. */
    fun errorDe(campo: String): String? = errores[campo]?.firstOrNull()

    /** Texto final de una alerta: si el back pidió esperar (429), dice cuánto. */
    val mensajeParaMostrar: String
        get() = when {
            codigo == CodigosError.INTENTOS_AGOTADOS && reintentarEn != null ->
                "Hiciste demasiados intentos fallidos. Por seguridad, podrás intentarlo de nuevo en " +
                    "${formatearEspera(reintentarEn)} o restablecer tu contraseña ahora."
            codigo == CodigosError.DEMASIADAS_SOLICITUDES && reintentarEn != null ->
                "Hiciste demasiadas solicitudes. Podrás intentarlo de nuevo en ${formatearEspera(reintentarEn)}."
            else -> mensaje
        }

    private fun formatearEspera(segundos: Int): String {
        if (segundos < 60) return if (segundos == 1) "1 segundo" else "$segundos segundos"
        val minutos = (segundos + 59) / 60
        return if (minutos == 1) "1 minuto" else "$minutos minutos"
    }
}
