package com.pikafit.movil.avisos

import android.content.Context
import androidx.core.content.edit

/**
 * La sesión del socio para revisar comunicados con la app cerrada. El inicio de sesión la guarda con guardar() y
 * el cierre la borra con borrar(); la revisión renueva el token de acceso cuando vence.
 */
class SesionGuardada(contexto: Context) {

    private val preferencias = contexto.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    val tokenAcceso: String? get() = preferencias.getString(ACCESO, null)
    val tokenRenovacion: String? get() = preferencias.getString(RENOVACION, null)

    /** Desde cuándo avisar (lo devuelve el back en cada revisión); null la primera vez. */
    var desde: String?
        get() = preferencias.getString(DESDE, null)
        set(valor) = preferencias.edit { putString(DESDE, valor) }

    fun guardar(tokenAcceso: String, tokenRenovacion: String) {
        preferencias.edit {
            putString(ACCESO, tokenAcceso)
            putString(RENOVACION, tokenRenovacion)
        }
    }

    fun borrar() {
        preferencias.edit { clear() }
    }

    private companion object {
        const val ARCHIVO = "sesion_avisos"
        const val ACCESO = "token_acceso"
        const val RENOVACION = "token_renovacion"
        const val DESDE = "avisos_desde"
    }
}
