package com.pikafit.movil.feature.acceso.presentacion.activar

import com.pikafit.movil.core.dominio.error.CodigosError
import com.pikafit.movil.core.dominio.error.ErrorDominio
import com.pikafit.movil.core.dominio.validacion.Validaciones

/** Errores del back que se muestran bajo los campos y no en la alerta. */
private val ERRORES_DE_CAMPO = setOf(CodigosError.CODIGO_INVALIDO_O_VENCIDO, CodigosError.DATOS_INVALIDOS)

data class ActivarCuentaEstado(
    val correo: String = "",
    val codigo: String = "",
    val intentado: Boolean = false,
    val cargando: Boolean = false,
    val error: ErrorDominio? = null,
    val sacudir: Int = 0,
) {
    val errorCorreo: String?
        get() = (if (intentado) Validaciones.correo(correo) else null) ?: error?.errorDe("correo")

    val errorCodigo: String?
        get() = (if (intentado) Validaciones.codigo(codigo) else null)
            ?: error?.let { if (it.codigo == CodigosError.CODIGO_INVALIDO_O_VENCIDO) it.mensaje else it.errorDe("codigo") }

    val alerta: String?
        get() = error?.takeIf { it.codigo !in ERRORES_DE_CAMPO }?.mensajeParaMostrar

    internal fun sinErrorDeCampo(): ErrorDominio? = error?.takeIf { it.codigo !in ERRORES_DE_CAMPO }
}

sealed interface ActivarCuentaEvento {
    data class Verificado(val correo: String, val autorizacion: String) : ActivarCuentaEvento
}
