package com.pikafit.movil.core.dominio.repositorio

import com.pikafit.movil.core.dominio.error.Resultado

/** Pasos de la cuenta que no abren sesión: activación (código) y recuperación de la contraseña. */
interface CuentaRepositorio {

    /** Activación, paso 1: el código del correo de bienvenida → autorización para crear la contraseña. */
    suspend fun verificarActivacion(correo: String, codigo: String): Resultado<String>

    /** Recuperación, paso 1: pide el código (la respuesta es la misma exista o no el correo). */
    suspend fun solicitarRecuperacion(correo: String): Resultado<Unit>

    /** Recuperación, paso 2: el código → autorización para cambiar la contraseña. */
    suspend fun verificarRecuperacion(correo: String, codigo: String): Resultado<String>

    /** Recuperación, paso 3: la nueva contraseña (cierra todas las sesiones). */
    suspend fun cambiarContrasena(autorizacion: String, contrasena: String): Resultado<Unit>
}
