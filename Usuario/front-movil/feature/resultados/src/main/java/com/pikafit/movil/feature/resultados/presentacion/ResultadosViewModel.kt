package com.pikafit.movil.feature.resultados.presentacion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.ArchivoResultado
import com.pikafit.movil.core.dominio.modelo.ProgresoSubida
import com.pikafit.movil.core.dominio.plataforma.LectorArchivos
import com.pikafit.movil.core.dominio.plataforma.VisorDocumentos
import com.pikafit.movil.core.dominio.repositorio.ResultadosRepositorio
import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * "Mis resultados": el socio ve los PDF del chequeo que subió, los abre, los elimina y sube otros. Si elimina el
 * último, el chequeo vuelve a quedar pendiente y la app lo lleva a las clínicas (lo decide la sesión, no esta pantalla).
 */
@HiltViewModel
class ResultadosViewModel @Inject constructor(
    private val resultados: ResultadosRepositorio,
    private val sesion: SesionRepositorio,
    private val lector: LectorArchivos,
    private val visor: VisorDocumentos,
) : ViewModel() {

    private val _estado = MutableStateFlow(ResultadosEstado())
    val estado: StateFlow<ResultadosEstado> = _estado.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        _estado.update { it.copy(errorCarga = null) }
        viewModelScope.launch {
            when (val resultado = resultados.ver()) {
                is Resultado.Exito -> _estado.update { it.copy(datos = resultado.valor) }
                is Resultado.Fallo -> _estado.update { it.copy(errorCarga = resultado.error.mensaje) }
            }
        }
    }

    /** Recibe lo que eligió en el selector del sistema (sus referencias); la plataforma los lee. */
    fun subir(referencias: List<String>) {
        if (referencias.isEmpty() || !_estado.value.puedeSubir) return
        _estado.update { it.copy(aviso = null, subiendo = 0) }
        // Si sale de la pantalla, viewModelScope corta la subida en curso
        viewModelScope.launch {
            val archivos = lector.leer(referencias)
            resultados.subir(archivos).collect { progreso ->
                when (progreso) {
                    is ProgresoSubida.Avance ->
                        _estado.update { it.copy(subiendo = (progreso.fraccion * PORCIENTO).roundToInt().coerceAtMost(MAXIMO_EN_CURSO)) }
                    is ProgresoSubida.Lista -> {
                        _estado.update { it.copy(datos = progreso.resultados, subiendo = null) }
                        sesion.actualizar()
                    }
                    is ProgresoSubida.Fallida -> _estado.update { it.copy(aviso = progreso.mensajes.joinToString(" "), subiendo = null) }
                }
            }
        }.also { trabajo -> trabajo.invokeOnCompletion { _estado.update { it.copy(subiendo = null) } } }
    }

    fun ver(archivo: ArchivoResultado) {
        if (_estado.value.abriendo != null) return
        _estado.update { it.copy(abriendo = archivo.codigo, aviso = null) }
        viewModelScope.launch {
            when (val resultado = resultados.archivo(archivo.codigo)) {
                is Resultado.Exito -> {
                    val abierto = visor.abrir(archivo.nombre, TIPO_PDF, resultado.valor)
                    if (!abierto) _estado.update { it.copy(aviso = "Instala una app para ver PDF y vuelve a intentarlo.") }
                }
                is Resultado.Fallo -> _estado.update { it.copy(aviso = resultado.error.mensaje) }
            }
            _estado.update { it.copy(abriendo = null) }
        }
    }

    fun pedirEliminar(codigo: String) = _estado.update { it.copy(porEliminar = codigo, aviso = null) }

    fun cancelarEliminar() = _estado.update { it.copy(porEliminar = null) }

    fun eliminar(codigo: String) {
        if (_estado.value.eliminando != null) return
        _estado.update { it.copy(eliminando = codigo, aviso = null) }
        viewModelScope.launch {
            when (val resultado = resultados.eliminar(codigo)) {
                is Resultado.Exito -> {
                    _estado.update { it.copy(datos = resultado.valor, porEliminar = null) }
                    sesion.actualizar()
                }
                is Resultado.Fallo -> _estado.update { it.copy(aviso = resultado.error.mensaje) }
            }
            _estado.update { it.copy(eliminando = null) }
        }
    }

    private companion object {
        const val PORCIENTO = 100
        const val MAXIMO_EN_CURSO = 99
        const val TIPO_PDF = "application/pdf"
    }
}
