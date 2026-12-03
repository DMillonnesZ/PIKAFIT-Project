package com.pikafit.movil.feature.acceso.presentacion.recuperar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import com.pikafit.movil.core.dominio.error.CodigosError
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

/** Recuperación, paso 1: pide el correo y solicita el código de 6 dígitos. */
@HiltViewModel(assistedFactory = RecuperarAccesoViewModelFactory::class)
class RecuperarAccesoViewModel @AssistedInject constructor(
    private val cuenta: CuentaRepositorio,
    @Assisted correoInicial: String,
) : ViewModel() {

    private val _estado = MutableStateFlow(RecuperarAccesoEstado(correo = correoInicial))
    val estado: StateFlow<RecuperarAccesoEstado> = _estado.asStateFlow()

    private val _eventos = Channel<RecuperarAccesoEvento>(Channel.BUFFERED)
    val eventos: Flow<RecuperarAccesoEvento> = _eventos.receiveAsFlow()

    fun cambiarCorreo(valor: String) = _estado.update {
        it.copy(correo = valor, error = it.error?.takeIf { e -> e.codigo != CodigosError.DATOS_INVALIDOS })
    }

    fun enviar() {
        val actual = _estado.value
        if (actual.cargando) return
        if (Validaciones.correo(actual.correo) != null) {
            _estado.update { it.copy(intentado = true, error = null, sacudir = it.sacudir + 1) }
            return
        }
        _estado.update { it.copy(intentado = true, cargando = true, error = null) }
        viewModelScope.launch {
            val limpio = actual.correo.trim()
            when (val resultado = cuenta.solicitarRecuperacion(limpio)) {
                is Resultado.Exito -> {
                    _estado.update { it.copy(cargando = false) }
                    _eventos.send(RecuperarAccesoEvento.CodigoEnviado(limpio))
                }
                is Resultado.Fallo -> _estado.update {
                    it.copy(cargando = false, error = resultado.error, sacudir = it.sacudir + 1)
                }
            }
        }
    }
}
