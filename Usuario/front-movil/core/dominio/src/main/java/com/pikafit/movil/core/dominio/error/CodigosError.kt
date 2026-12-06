package com.pikafit.movil.core.dominio.error

/** Códigos de error del back (ErrorResponse.codigo) y los que solo genera la app. */
object CodigosError {
    const val DATOS_INVALIDOS = "DATOS_INVALIDOS"
    const val CREDENCIALES_INVALIDAS = "CREDENCIALES_INVALIDAS"
    const val CUENTA_NO_ACTIVADA = "CUENTA_NO_ACTIVADA"
    const val NO_REGISTRADO = "NO_REGISTRADO"
    const val SESION_INVALIDA = "SESION_INVALIDA"
    const val CHEQUEO_PENDIENTE = "CHEQUEO_PENDIENTE"
    const val CODIGO_INVALIDO_O_VENCIDO = "CODIGO_INVALIDO_O_VENCIDO"
    const val CODIGO_VENCIDO = "CODIGO_VENCIDO"
    const val DEMASIADAS_SOLICITUDES = "DEMASIADAS_SOLICITUDES"
    const val INTENTOS_AGOTADOS = "INTENTOS_AGOTADOS"

    // Solo de la app: el back no llegó a responder
    const val SIN_CONEXION = "SIN_CONEXION"
    const val TIEMPO_AGOTADO = "TIEMPO_AGOTADO"
    const val ERROR_DESCONOCIDO = "ERROR_DESCONOCIDO"
}
