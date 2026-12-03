package com.pikafit.movil.feature.acceso.presentacion.flujo

import androidx.lifecycle.ViewModel
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Lo que comparten los pasos: el correo al que se envió el código y la autorización para la nueva contraseña. */
data class DatosFlujo(val correo: String = "", val autorizacion: String? = null)

/**
 * Vive mientras dura la recuperación o la activación (está atado al grafo de esos pasos, no a una pantalla) y guarda
 * lo que pasa de un paso a otro. La autorización queda solo en memoria: nunca en la ruta ni en el disco.
 */
@HiltViewModel(assistedFactory = FlujoCuentaViewModelFactory::class)
class FlujoCuentaViewModel @AssistedInject constructor(@Assisted correoInicial: String) : ViewModel() {

    private val _datos = MutableStateFlow(DatosFlujo(correo = correoInicial))
    val datos: StateFlow<DatosFlujo> = _datos.asStateFlow()

    /** Un código nuevo invalida cualquier autorización anterior. */
    fun codigoEnviado(correo: String) {
        _datos.value = DatosFlujo(correo = correo)
    }

    fun codigoVerificado(correo: String, autorizacion: String) {
        _datos.value = DatosFlujo(correo = correo, autorizacion = autorizacion)
    }
}
