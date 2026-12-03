package com.pikafit.movil.feature.acceso.presentacion.codigo

import com.pikafit.movil.core.dominio.error.CodigosError
import com.pikafit.movil.core.dominio.error.ErrorDominio
import com.pikafit.movil.core.dominio.validacion.Validaciones

/** Errores del back que se muestran bajo las casillas y no en la alerta. */
internal val ERRORES_DEL_CODIGO = setOf(CodigosError.CODIGO_INVALIDO_O_VENCIDO, CodigosError.DATOS_INVALIDOS)

data class VerificarCodigoEstado(
    val correo: String,
    val codigo: String = "",
    val intentado: Boolean = false,
    val cargando: Boolean = false,
    val reenviando: Boolean = false,
    val reenviado: Boolean = false,
    val error: ErrorDominio? = null,
    val sacudir: Int = 0,
) {
    val errorCodigo: String?
        get() = (if (intentado) Validaciones.codigo(codigo) else null)
            ?: error?.let { if (it.codigo == CodigosError.CODIGO_INVALIDO_O_VENCIDO) it.mensaje else it.errorDe("codigo") }

    val alerta: String?
        get() = error?.takeIf { it.codigo !in ERRORES_DEL_CODIGO }?.mensajeParaMostrar
}

sealed interface VerificarCodigoEvento {
    data class Verificado(val correo: String, val autorizacion: String) : VerificarCodigoEvento
    data class Reenviado(val correo: String) : VerificarCodigoEvento
}
