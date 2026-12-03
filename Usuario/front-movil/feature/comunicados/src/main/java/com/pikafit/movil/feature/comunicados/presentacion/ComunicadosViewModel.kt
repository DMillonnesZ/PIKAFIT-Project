package com.pikafit.movil.feature.comunicados.presentacion

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.TipoComunicado
import com.pikafit.movil.core.dominio.repositorio.ComunicadosRepositorio
import com.pikafit.movil.core.navegacion.Comunicados
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Comunicados del gimnasio para su sede o para todas, del más reciente al más antiguo. Al abrirla todos quedan vistos
 * (el número de la campana vuelve a 0); si llega uno nuevo mientras está abierta, la lista se vuelve a cargar. Si llega
 * desde una notificación (ver), ese queda abierto y a la vista.
 */
@HiltViewModel
class ComunicadosViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    private val comunicados: ComunicadosRepositorio,
) : ViewModel() {

    private val _estado = MutableStateFlow(ComunicadosEstado(ver = estadoGuardado.toRoute<Comunicados>().ver))
    val estado: StateFlow<ComunicadosEstado> = _estado.asStateFlow()

    init {
        cargar()
        viewModelScope.launch { comunicados.marcarVistos() }
        // Llegó uno nuevo con la pantalla abierta: queda visto y se recarga
        viewModelScope.launch {
            comunicados.noLeidos.drop(1).filter { it > 0 }.collect {
                comunicados.marcarVistos()
                cargar()
            }
        }
    }

    fun cargar() {
        val ver = _estado.value.ver
        viewModelScope.launch {
            val elegido = ver?.let { async { comunicados.detalle(it) } }
            when (val primera = comunicados.listar(1)) {
                is Resultado.Exito -> {
                    val lista = primera.valor.comunicados
                    // El de la notificación va primero si no está entre los más recientes
                    val extra = (elegido?.await() as? Resultado.Exito)?.valor
                        ?.takeIf { uno -> lista.none { it.identificador == uno.identificador } }
                    _estado.update {
                        it.copy(comunicados = listOfNotNull(extra) + lista, pagina = 1, hayMas = primera.valor.hayMas, error = null)
                    }
                }
                is Resultado.Fallo -> _estado.update { it.copy(error = primera.error.mensaje) }
            }
        }
    }

    fun verMas() {
        val actual = _estado.value
        if (actual.cargandoMas) return
        _estado.update { it.copy(cargandoMas = true, error = null) }
        viewModelScope.launch {
            when (val siguiente = comunicados.listar(actual.pagina + 1)) {
                is Resultado.Exito -> _estado.update { estado ->
                    val vistos = estado.comunicados.orEmpty().map { it.identificador }.toSet()
                    estado.copy(
                        comunicados = estado.comunicados.orEmpty() + siguiente.valor.comunicados.filter { it.identificador !in vistos },
                        pagina = actual.pagina + 1,
                        hayMas = siguiente.valor.hayMas,
                    )
                }
                is Resultado.Fallo -> _estado.update { it.copy(error = siguiente.error.mensaje) }
            }
            _estado.update { it.copy(cargandoMas = false) }
        }
    }

    /** Tocar el filtro elegido lo quita. */
    fun filtrar(tipo: TipoComunicado?) = _estado.update { it.copy(filtro = if (tipo != null && it.filtro == tipo) null else tipo) }
}
