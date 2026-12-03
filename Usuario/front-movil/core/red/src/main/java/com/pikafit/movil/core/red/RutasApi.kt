package com.pikafit.movil.core.red

/**
 * Rutas de la API de Usuario, relativas a <url del back>/api/v1/. Escritas una sola vez: si el back cambia una ruta,
 * solo se toca este archivo.
 */
object RutasApi {
    const val BASE = "api/v1/"

    const val SESION = "auth/sesion"
    const val SESION_GOOGLE = "auth/sesion/google"
    const val RENOVACION = "auth/sesion/renovacion"
    const val CIERRE = "auth/sesion/cierre"
    const val ACTIVACION_VERIFICACION = "auth/activacion/verificacion"
    const val ACTIVACION = "auth/activacion"
    const val RECUPERACION = "auth/recuperacion"
    const val RECUPERACION_VERIFICACION = "auth/recuperacion/verificacion"
    const val RECUPERACION_CONTRASENA = "auth/recuperacion/contrasena"

    const val ESTADO_SESION = "sesion"
    const val AVISOS = "comunicados/avisos"

    const val CLINICAS_CERCANAS = "clinicas/cercanas"
    const val CLINICA = "clinicas/{identificador}"
    const val CLINICA_RUTA = "clinicas/{identificador}/ruta"
    const val CLINICA_ATENCION = "clinicas/{identificador}/atencion"
    const val ATENCION = "atencion"
    const val ATENCION_ESCANEO = "atencion/escaneo"

    const val RESULTADOS = "resultados"
    const val RESULTADO_ARCHIVO = "resultados/{codigo}/archivo"
    const val RESULTADO = "resultados/{codigo}"

    // Espacio del socio (piden el chequeo completo)
    const val RUTINAS = "rutinas"
    const val RUTINA = "rutinas/{codigo}"
    const val RECOMENDACION = "rutinas/recomendacion"
    const val PASE = "pase"
}
