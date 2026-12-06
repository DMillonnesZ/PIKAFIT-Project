package com.pikafit.movil.feature.acceso.presentacion.contrasena

import com.pikafit.movil.core.dominio.error.CodigosError
import com.pikafit.movil.core.dominio.error.ErrorDominio
import com.pikafit.movil.core.dominio.validacion.Validaciones
import com.pikafit.movil.feature.acceso.presentacion.flujo.ModoFlujo

data class NuevaContrasenaEstado(
    val modo: ModoFlujo,
    val nueva: String = "",
    val confirmacion: String = "",
    val aceptaTerminos: Boolean = false,
    val intentado: Boolean = false,
    val cargando: Boolean = false,
    val error: ErrorDominio? = null,
    val sacudir: Int = 0,
) {
    val activacion: Boolean get() = modo == ModoFlujo.Activacion

    /** El back puede rechazar además una contraseña muy común o parecida a sus datos: va en el mismo lugar. */
    val errorNueva: String?
        get() = (if (intentado) Validaciones.nuevaContrasena(nueva) else null)
            ?: error?.errores?.get("contrasena")?.joinToString(" ")

    val errorConfirmacion: String?
        get() = if (intentado) Validaciones.confirmacion(confirmacion, nueva) else null

    val errorTerminos: String?
        get() = (if (intentado && activacion && !aceptaTerminos) TERMINOS_OBLIGATORIOS else null)
            ?: error?.errorDe("acepta_terminos")

    val alerta: String?
        get() = error?.takeIf { it.codigo != CodigosError.DATOS_INVALIDOS }?.mensajeParaMostrar

    private companion object {
        const val TERMINOS_OBLIGATORIOS = "Debes aceptar los términos y condiciones para continuar."
    }
}

sealed interface NuevaContrasenaEvento {
    /** Recuperación terminada: "¡Listo!" para iniciar sesión (la activación entra directo a su espacio). */
    data object Actualizada : NuevaContrasenaEvento

    /** La autorización venció, ya se usó o el código cambió: hay que volver a ingresar el código. */
    data object Vencida : NuevaContrasenaEvento
}
