package com.pikafit.movil.feature.acceso.presentacion.contrasena

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import com.pikafit.movil.core.dominio.error.CodigosError
import com.pikafit.movil.core.dominio.error.ErrorDominio
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.repositorio.CuentaRepositorio
import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio
import com.pikafit.movil.core.dominio.validacion.Validaciones
import com.pikafit.movil.feature.acceso.presentacion.flujo.ModoFlujo
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Último paso: la nueva contraseña (recuperación) o la primera, con los términos (activación). La activación abre la
 * sesión al terminar; la recuperación lleva a "¡Listo!" para iniciar sesión.
 */
@HiltViewModel(assistedFactory = NuevaContrasenaViewModelFactory::class)
class NuevaContrasenaViewModel @AssistedInject constructor(
    private val cuenta: CuentaRepositorio,
    private val sesion: SesionRepositorio,
    @Assisted modo: ModoFlujo,
    @Assisted private val autorizacion: String,
) : ViewModel() {

    private val _estado = MutableStateFlow(NuevaContrasenaEstado(modo = modo))
    val estado: StateFlow<NuevaContrasenaEstado> = _estado.asStateFlow()

    private val _eventos = Channel<NuevaContrasenaEvento>(Channel.BUFFERED)
    val eventos: Flow<NuevaContrasenaEvento> = _eventos.receiveAsFlow()

    fun cambiarNueva(valor: String) = _estado.update {
        it.copy(nueva = valor, error = it.error?.takeIf { e -> e.errores["contrasena"] == null })
    }

    fun cambiarConfirmacion(valor: String) = _estado.update { it.copy(confirmacion = valor) }

    fun cambiarTerminos(marcada: Boolean) = _estado.update {
        it.copy(aceptaTerminos = marcada, error = it.error?.takeIf { e -> e.errorDe("acepta_terminos") == null })
    }

    fun guardar() {
        val actual = _estado.value
        if (actual.cargando) return
        val invalido = Validaciones.nuevaContrasena(actual.nueva) != null ||
            Validaciones.confirmacion(actual.confirmacion, actual.nueva) != null ||
            (actual.activacion && !actual.aceptaTerminos)
        if (invalido) {
            _estado.update { it.copy(intentado = true, error = null, sacudir = it.sacudir + 1) }
            return
        }
        _estado.update { it.copy(intentado = true, cargando = true, error = null) }
        viewModelScope.launch {
            // La activación abre la sesión: al conectarse, la navegación lo lleva a su inicio
            val error: ErrorDominio? = if (actual.activacion) {
                (sesion.activar(autorizacion, actual.nueva, actual.aceptaTerminos) as? Resultado.Fallo)?.error
            } else {
                (cuenta.cambiarContrasena(autorizacion, actual.nueva) as? Resultado.Fallo)?.error
            }
            if (error == null) {
                _estado.update { it.copy(cargando = false) }
                if (!actual.activacion) _eventos.send(NuevaContrasenaEvento.Actualizada)
                return@launch
            }
            if (error.errorDe("autorizacion") != null || error.codigo == CodigosError.CODIGO_VENCIDO) {
                _estado.update { it.copy(cargando = false) }
                _eventos.send(NuevaContrasenaEvento.Vencida)
            } else {
                _estado.update { it.copy(cargando = false, error = error, sacudir = it.sacudir + 1) }
            }
        }
    }
}
