package com.pikafit.movil.feature.acceso.presentacion.iniciarsesion

import com.pikafit.movil.core.dominio.error.CodigosError
import com.pikafit.movil.core.dominio.error.ErrorDominio
import com.pikafit.movil.core.dominio.validacion.Validaciones

/** Aviso del rayo sobre el login: la cuenta existe pero no se activó, o el correo no es de un socio. */
sealed interface AvisoAcceso {
    data class Activar(val correo: String) : AvisoAcceso
    data object NoSocio : AvisoAcceso
}

/** Todo lo que dibuja la pantalla de inicio de sesión. Los mensajes de cada campo se calculan aquí, no en la UI. */
data class IniciarSesionEstado(
    val correo: String = "",
    val contrasena: String = "",
    val intentado: Boolean = false,
    val cargando: Boolean = false,
    val conGoogle: Boolean = false,
    val error: ErrorDominio? = null,
    val intentosFallidos: Int = 0,
    val sacudir: Int = 0,
    val sesionVencida: Boolean = false,
    val aviso: AvisoAcceso? = null,
) {
    val errorCorreo: String?
        get() = (if (intentado) Validaciones.correo(correo) else null) ?: error?.errorDe("correo")

    val errorContrasena: String?
        get() = (if (intentado) Validaciones.contrasena(contrasena) else null) ?: error?.errorDe("contrasena")

    /** Los errores de validación van bajo cada campo; los demás (credenciales, cuenta inactiva…) en la alerta. */
    val alerta: String?
        get() = error?.takeIf { it.codigo != CodigosError.DATOS_INVALIDOS }?.mensajeParaMostrar

    /** Tras varios fallos (o con el correo bloqueado) se ofrece restablecer la contraseña. */
    val sugerirRestablecer: Boolean
        get() = intentosFallidos >= INTENTOS_PARA_SUGERIR || error?.codigo == CodigosError.INTENTOS_AGOTADOS

    val ocupado: Boolean get() = cargando || conGoogle

    private companion object {
        const val INTENTOS_PARA_SUGERIR = 3
    }
}
