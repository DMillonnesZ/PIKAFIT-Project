package com.pikafit.movil.feature.acceso.presentacion.recuperar

import com.pikafit.movil.core.dominio.error.CodigosError
import com.pikafit.movil.core.dominio.error.ErrorDominio
import com.pikafit.movil.core.dominio.validacion.Validaciones

data class RecuperarAccesoEstado(
    val correo: String = "",
    val intentado: Boolean = false,
    val cargando: Boolean = false,
    val error: ErrorDominio? = null,
    val sacudir: Int = 0,
) {
    val errorCorreo: String?
        get() = (if (intentado) Validaciones.correo(correo) else null) ?: error?.errorDe("correo")

    val alerta: String?
        get() = error?.takeIf { it.codigo != CodigosError.DATOS_INVALIDOS }?.mensajeParaMostrar
}

sealed interface RecuperarAccesoEvento {
    data class CodigoEnviado(val correo: String) : RecuperarAccesoEvento
}
