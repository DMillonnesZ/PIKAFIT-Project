package com.pikafit.movil.feature.acceso.presentacion.activar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.repositorio.CuentaRepositorio
import com.pikafit.movil.core.dominio.validacion.Validaciones
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Activación, paso 1: correo y el código del correo de bienvenida que llegó cuando el gimnasio lo inscribió. Luego
 * crea su contraseña y acepta los términos.
 */
@HiltViewModel(assistedFactory = ActivarCuentaViewModelFactory::class)
class ActivarCuentaViewModel @AssistedInject constructor(
    private val cuenta: CuentaRepositorio,
    @Assisted correoInicial: String,
) : ViewModel() {

    private val _estado = MutableStateFlow(ActivarCuentaEstado(correo = correoInicial))
    val estado: StateFlow<ActivarCuentaEstado> = _estado.asStateFlow()

    private val _eventos = Channel<ActivarCuentaEvento>(Channel.BUFFERED)
    val eventos: Flow<ActivarCuentaEvento> = _eventos.receiveAsFlow()

    fun cambiarCorreo(valor: String) = _estado.update { it.copy(correo = valor, error = it.sinErrorDeCampo()) }

    fun cambiarCodigo(valor: String) = _estado.update { it.copy(codigo = valor, error = it.sinErrorDeCampo()) }

    fun verificar() {
        val actual = _estado.value
        if (actual.cargando) return
        if (Validaciones.correo(actual.correo) != null || Validaciones.codigo(actual.codigo) != null) {
            _estado.update { it.copy(intentado = true, error = null, sacudir = it.sacudir + 1) }
            return
        }
        _estado.update { it.copy(intentado = true, cargando = true, error = null) }
        viewModelScope.launch {
            val limpio = actual.correo.trim()
            when (val resultado = cuenta.verificarActivacion(limpio, actual.codigo)) {
                is Resultado.Exito -> {
                    _estado.update { it.copy(cargando = false) }
                    _eventos.send(ActivarCuentaEvento.Verificado(limpio, resultado.valor))
                }
                is Resultado.Fallo -> _estado.update {
                    it.copy(cargando = false, error = resultado.error, codigo = "", intentado = false, sacudir = it.sacudir + 1)
                }
            }
        }
    }
}
