package com.pikafit.movil.feature.clinicas.presentacion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.ClinicaResumen
import com.pikafit.movil.core.dominio.modelo.EstadoSesion
import com.pikafit.movil.core.dominio.modelo.ProgresoSubida
import com.pikafit.movil.core.dominio.modelo.Punto
import com.pikafit.movil.core.dominio.plataforma.LectorArchivos
import com.pikafit.movil.core.dominio.plataforma.Ubicacion
import com.pikafit.movil.core.dominio.repositorio.ClinicasRepositorio
import com.pikafit.movil.core.dominio.repositorio.ResultadosRepositorio
import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio
import com.pikafit.movil.core.ui.plataforma.LecturaQr
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

sealed interface ClinicasEvento {
    /** Chequeo completo: entra al espacio del socio. */
    data object IrAlEspacio : ClinicasEvento
}

/**
 * Inicio del socio: las clínicas afiliadas de la más cercana a la más lejana (con su ubicación en tiempo real), la
 * atención del día (pedir, cancelar, escanear el QR de la recepción) y subir los resultados. No conoce Context: la
 * ubicación y los archivos llegan por contratos y el escáner lo abre la pantalla.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class ClinicasViewModel @Inject constructor(
    private val sesion: SesionRepositorio,
    private val clinicas: ClinicasRepositorio,
    private val resultados: ResultadosRepositorio,
    private val ubicacion: Ubicacion,
    private val lector: LectorArchivos,
) : ViewModel() {

    private val _estado = MutableStateFlow(ClinicasEstado())
    val estado: StateFlow<ClinicasEstado> = _estado.asStateFlow()

    private val _eventos = Channel<ClinicasEvento>(Channel.BUFFERED)
    val eventos: Flow<ClinicasEvento> = _eventos.receiveAsFlow()

    /** Última posición (para saber si llegó a la clínica) y la usada en la consulta (cambia cada 100 m). */
    private var posicion: Punto? = null
    private var posicionConsultada: Punto? = null
    private var subida: Job? = null

    init {
        sesion.estado
            .onEach { actual ->
                if (actual is EstadoSesion.Conectado) _estado.update { it.copy(pendientes = actual.socio.pendientes) }
            }
            .launchIn(viewModelScope)
        // El buscador consulta tras una pausa, no por cada letra
        _estado.map { it.busqueda.trim() }
            .distinctUntilChanged()
            .drop(1)
            .debounce(PAUSA_BUSQUEDA_MS)
            .onEach { cargarLista() }
            .launchIn(viewModelScope)
        viewModelScope.launch {
            sesion.actualizar()
            cargarLimite()
        }
    }

    /**
     * Mientras la pantalla está visible: la lista cada minuto (abierta o cerrada cambia con la hora), la atención cada
     * 5 s si está pendiente y la ubicación en tiempo real. La pantalla la llama al mostrarse y se corta al ocultarse.
     */
    suspend fun vigilar(): Unit = coroutineScope {
        launch {
            _estado.map { it.ubicacionPermitida && it.orden == Orden.CercaDeMi }
                .distinctUntilChanged()
                .flatMapLatest { usar -> if (usar) ubicacion.actualizaciones() else emptyFlow() }
                .collect { punto -> nuevaPosicion(punto) }
        }
        launch {
            while (true) {
                cargarLista()
                delay(REVISAR_LISTA_MS)
            }
        }
        launch {
            while (true) {
                revisarAtencion()
                delay(if (_estado.value.atencionPendiente != null) REVISAR_ATENCION_MS else REVISAR_LISTA_MS)
            }
        }
    }

    fun permisoUbicacion(concedido: Boolean) = _estado.update { it.copy(ubicacionPermitida = concedido) }

    fun buscar(texto: String) = _estado.update { it.copy(busqueda = texto.take(MAXIMO_BUSQUEDA)) }

    fun cambiarOrden(orden: Orden) {
        _estado.update { it.copy(orden = orden) }
        viewModelScope.launch { cargarLista() }
    }

    fun cambiarConServicio(valor: Boolean) {
        _estado.update { it.copy(conServicio = valor) }
        viewModelScope.launch { cargarLista() }
    }

    fun verTodas() {
        _estado.update { it.copy(busqueda = "", conServicio = false) }
        viewModelScope.launch { cargarLista() }
    }

    fun reintentar() {
        _estado.update { it.copy(errorCarga = null) }
        viewModelScope.launch { cargarLista() }
    }

    /** Pedirla en otra clínica reemplaza la pendiente: antes se confirma el cambio. */
    fun quererAtencion(clinica: ClinicaResumen) {
        val actual = _estado.value.atencionPendiente
        if (actual != null && actual.clinicaIdentificador != clinica.identificador) {
            _estado.update { it.copy(cambio = CambioDeClinica(actual.clinicaNombre, clinica)) }
            return
        }
        pedirAtencion(clinica)
    }

    fun confirmarCambio() {
        val cambio = _estado.value.cambio ?: return
        _estado.update { it.copy(cambio = null) }
        pedirAtencion(cambio.hacia)
    }

    fun cerrarCambio() = _estado.update { it.copy(cambio = null) }

    private fun pedirAtencion(clinica: ClinicaResumen) {
        _estado.update { it.copy(pidiendo = clinica.identificador, errorAccion = null) }
        viewModelScope.launch {
            when (val resultado = clinicas.pedirAtencion(clinica.identificador)) {
                is Resultado.Exito -> _estado.update {
                    it.copy(
                        pidiendo = null,
                        atencion = resultado.valor,
                        celebracion = Celebracion("¡Atención solicitada!", resultado.valor.clinicaNombre),
                    )
                }
                is Resultado.Fallo -> _estado.update { it.copy(pidiendo = null, errorAccion = resultado.error.mensaje) }
            }
        }
    }

    fun cancelarAtencion() {
        _estado.update { it.copy(cancelando = true, errorAccion = null) }
        viewModelScope.launch {
            when (val resultado = clinicas.cancelarAtencion()) {
                is Resultado.Exito -> _estado.update { it.copy(cancelando = false, atencion = null) }
                is Resultado.Fallo -> _estado.update { it.copy(cancelando = false, errorAccion = resultado.error.mensaje) }
            }
        }
    }

    /** La pantalla abrió el escáner y trae lo que leyó: el QR de la recepción registra la atención. */
    fun qrLeido(lectura: LecturaQr) {
        when (lectura) {
            LecturaQr.Cancelada -> Unit
            is LecturaQr.Fallida -> _estado.update { it.copy(errorAccion = lectura.mensaje) }
            is LecturaQr.Leida -> viewModelScope.launch {
                when (val resultado = clinicas.escanearQr(lectura.texto)) {
                    is Resultado.Exito -> {
                        _estado.update {
                            it.copy(
                                atencion = resultado.valor,
                                errorAccion = null,
                                celebracion = Celebracion("¡Atención registrada!", resultado.valor.clinicaNombre),
                            )
                        }
                        // "Subir resultados" se habilita sin recargar
                        sesion.actualizar()
                    }
                    is Resultado.Fallo -> _estado.update { it.copy(errorAccion = resultado.error.mensaje) }
                }
            }
        }
    }

    fun terminarCelebracion() = _estado.update { it.copy(celebracion = null) }

    /** Los PDF que eligió (referencias del selector del sistema): se leen y se suben con el avance real. */
    fun subirResultados(referencias: List<String>) {
        if (referencias.isEmpty() || _estado.value.debeAtenderse || _estado.value.subida is EstadoSubida.Subiendo) return
        subida?.cancel()
        subida = viewModelScope.launch {
            val cantidad = referencias.size
            _estado.update { it.copy(subida = EstadoSubida.Subiendo(0, cantidad)) }
            val archivos = lector.leer(referencias)
            if (archivos.isEmpty()) {
                _estado.update { it.copy(subida = EstadoSubida.Error(listOf(NO_SE_LEYO))) }
                return@launch
            }
            resultados.subir(archivos).collect { progreso ->
                when (progreso) {
                    is ProgresoSubida.Avance -> _estado.update {
                        it.copy(subida = EstadoSubida.Subiendo((progreso.fraccion * 100).toInt(), cantidad))
                    }
                    is ProgresoSubida.Lista -> {
                        _estado.update { it.copy(subida = EstadoSubida.Lista(cantidad)) }
                        sesion.actualizar()
                        delay(MOSTRAR_LISTO_MS)
                        _estado.update { it.copy(subida = EstadoSubida.Esperando) }
                    }
                    is ProgresoSubida.Fallida -> _estado.update { it.copy(subida = EstadoSubida.Error(progreso.mensajes)) }
                }
            }
        }
    }

    fun cancelarSubida() {
        subida?.cancel()
        _estado.update { it.copy(subida = EstadoSubida.Esperando) }
    }

    /** Sin el chequeo completo avisa qué le falta (el rayo); con él, entra a su espacio. */
    fun continuar() {
        if (_estado.value.chequeoCompleto) {
            viewModelScope.launch { _eventos.send(ClinicasEvento.IrAlEspacio) }
        } else {
            _estado.update { it.copy(avisoSeguir = true) }
        }
    }

    fun cerrarAvisoSeguir() = _estado.update { it.copy(avisoSeguir = false) }

    private suspend fun cargarLista() {
        val actual = _estado.value
        val punto = if (actual.orden == Orden.CercaDeMi) posicionConsultada else null
        when (val resultado = clinicas.cercanas(punto, actual.busqueda, actual.conServicio)) {
            is Resultado.Exito -> _estado.update { it.copy(datos = resultado.valor, errorCarga = null) }
            is Resultado.Fallo -> _estado.update { it.copy(errorCarga = resultado.error.mensaje) }
        }
    }

    private suspend fun revisarAtencion() {
        val resultado = clinicas.atencionActual(posicion)
        if (resultado is Resultado.Exito) {
            val antes = _estado.value.atencionPendiente
            _estado.update { it.copy(atencion = resultado.valor) }
            // La clínica registró la atención mientras tanto: se actualizan los pendientes
            if (antes != null && resultado.valor?.pendiente != true) sesion.actualizar()
        }
    }

    private suspend fun cargarLimite() {
        val resultado = resultados.ver()
        if (resultado is Resultado.Exito) {
            _estado.update { it.copy(limiteSubida = "PDF de hasta ${resultado.valor.tamanoMaximoMb} MB cada uno.") }
        }
    }

    /** Cada lectura del GPS; la lista se vuelve a pedir solo al moverse más de 100 m. */
    private suspend fun nuevaPosicion(punto: Punto) {
        posicion = punto
        val anterior = posicionConsultada
        if (anterior == null || metrosEntre(anterior, punto) > METROS_PARA_RECARGAR) {
            posicionConsultada = punto
            cargarLista()
        }
    }

    private fun metrosEntre(a: Punto, b: Punto): Double {
        val radio = 6_371_000.0
        val dLat = Math.toRadians(b.latitud - a.latitud)
        val dLon = Math.toRadians(b.longitud - a.longitud)
        val h = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(a.latitud)) * cos(Math.toRadians(b.latitud)) * sin(dLon / 2).pow(2)
        return 2 * radio * asin(sqrt(h))
    }

    private companion object {
        const val REVISAR_ATENCION_MS = 5_000L
        const val REVISAR_LISTA_MS = 60_000L
        const val PAUSA_BUSQUEDA_MS = 350L
        const val MOSTRAR_LISTO_MS = 2_500L
        const val METROS_PARA_RECARGAR = 100.0
        const val MAXIMO_BUSQUEDA = 80
        const val NO_SE_LEYO = "No pudimos leer el archivo. Elige otro PDF."
    }
}
