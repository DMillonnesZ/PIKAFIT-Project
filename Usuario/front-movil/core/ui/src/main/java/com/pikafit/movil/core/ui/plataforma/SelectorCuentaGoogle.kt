package com.pikafit.movil.core.ui.plataforma

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf

/** Lo que devuelve el selector de cuentas de Google. */
sealed interface EleccionGoogle {
    /** @param correo para el aviso "¡Activa tu cuenta!" si aún no la activó */
    data class Elegida(val idToken: String, val correo: String) : EleccionGoogle
    data object Cancelada : EleccionGoogle
    data class Fallida(val mensaje: String) : EleccionGoogle
}

/**
 * Contrato del inicio con Google. Mostrar el selector de cuentas es UI (necesita la pantalla), así que lo llama la
 * pantalla y le pasa al ViewModel solo el token: el ViewModel nunca conoce el Context. Lo implementa core:plataforma.
 */
interface SelectorCuentaGoogle {
    /** false si la app no tiene configurado el ID de cliente: el botón no aparece. */
    val disponible: Boolean

    suspend fun elegir(contexto: Context): EleccionGoogle
}

/** La app lo provee una sola vez, arriba de todo; las pantallas lo leen con LocalSelectorCuentaGoogle.current. */
val LocalSelectorCuentaGoogle = staticCompositionLocalOf<SelectorCuentaGoogle> {
    error("Falta proveer SelectorCuentaGoogle en la raíz de la app")
}
