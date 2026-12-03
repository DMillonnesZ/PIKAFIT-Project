package com.pikafit.movil.core.red

/**
 * Lo que la red necesita saber de la app (lo entrega el módulo app desde su BuildConfig).
 *
 * @param urlBack url del back de Usuario con "/" al final (http://10.0.2.2:8080/ en el emulador)
 * @param depurar registra la línea de cada petición (nunca cuerpos ni tokens)
 */
data class ConfiguracionRed(val urlBack: String, val depurar: Boolean)
