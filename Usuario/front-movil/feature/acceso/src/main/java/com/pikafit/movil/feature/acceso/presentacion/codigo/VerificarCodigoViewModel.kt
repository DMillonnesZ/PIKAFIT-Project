package com.pikafit.movil.feature.acceso.presentacion.codigo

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

/** Recuperación, paso 2: valida el código de 6 dígitos y permite pedir otro (el back espera un minuto entre envíos). */
@HiltViewModel(assistedFactory = VerificarCodigoViewModelFactory::class)
class VerificarCodigoViewModel @AssistedInject constructor(
    private val cuenta: CuentaRepositorio,
    @Assisted correo: String,
) : ViewModel() {

    private val _estado = MutableStateFlow(VerificarCodigoEstado(correo = correo))
    val estado: StateFlow<VerificarCodigoEstado> = _estado.asStateFlow()

    private val _eventos = Channel<VerificarCodigoEvento>(Channel.BUFFERED)
    val eventos: Flow<VerificarCodigoEvento> = _eventos.receiveAsFlow()

    /** Al escribir un código nuevo, el error del código anterior desaparece. */
    fun cambiarCodigo(valor: String) = _estado.update {
        it.copy(codigo = valor, error = it.error?.takeIf { e -> e.codigo !in ERRORES_DEL_CODIGO })
    }

    fun verificar() {
        val actual = _estado.value
        if (actual.cargando) return
        if (Validaciones.codigo(actual.codigo) != null) {
            _estado.update { it.copy(intentado = true, reenviado = false, error = null, sacudir = it.sacudir + 1) }
            return
        }
        _estado.update { it.copy(intentado = true, reenviado = false, cargando = true, error = null) }
        viewModelScope.launch {
            when (val resultado = cuenta.verificarRecuperacion(actual.correo, actual.codigo)) {
                is Resultado.Exito -> {
                    _estado.update { it.copy(cargando = false) }
                    _eventos.send(VerificarCodigoEvento.Verificado(actual.correo, resultado.valor))
                }
                // Las casillas se vacían a propósito: se muestra el mensaje del back
                is Resultado.Fallo -> _estado.update {
                    it.copy(cargando = false, error = resultado.error, codigo = "", intentado = false, sacudir = it.sacudir + 1)
                }
            }
        }
    }

    fun reenviar() {
        val actual = _estado.value
        if (actual.reenviando) return
        _estado.update { it.copy(reenviando = true, error = null, intentado = false, reenviado = false) }
        viewModelScope.launch {
            when (val resultado = cuenta.solicitarRecuperacion(actual.correo)) {
                is Resultado.Exito -> {
                    _estado.update { it.copy(reenviando = false, codigo = "", reenviado = true) }
                    _eventos.send(VerificarCodigoEvento.Reenviado(actual.correo))
                }
                is Resultado.Fallo -> _estado.update { it.copy(reenviando = false, error = resultado.error) }
            }
        }
    }
}
