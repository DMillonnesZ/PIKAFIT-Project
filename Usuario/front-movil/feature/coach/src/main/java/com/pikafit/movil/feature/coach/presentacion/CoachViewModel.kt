package com.pikafit.movil.feature.coach.presentacion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.ArchivoLocal
import com.pikafit.movil.core.dominio.modelo.EstadoSesion
import com.pikafit.movil.core.dominio.modelo.MensajeCoach
import com.pikafit.movil.core.dominio.modelo.ModeloCoach
import com.pikafit.movil.core.dominio.plataforma.Grabacion
import com.pikafit.movil.core.dominio.plataforma.Grabadora
import com.pikafit.movil.core.dominio.plataforma.LectorArchivos
import com.pikafit.movil.core.dominio.plataforma.OpcionVoz
import com.pikafit.movil.core.dominio.plataforma.Voz
import com.pikafit.movil.core.dominio.repositorio.CoachRepositorio
import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio
import com.pikafit.movil.feature.coach.presentacion.CoachEstado.Companion.CLAVE_SALUDO
import com.pikafit.movil.feature.coach.presentacion.CoachEstado.Companion.LARGO_MAXIMO
import com.pikafit.movil.feature.coach.presentacion.CoachEstado.Companion.MAXIMO_ADJUNTOS
import com.pikafit.movil.feature.coach.presentacion.CoachEstado.Companion.MAXIMO_AUDIO_SEGUNDOS
import com.pikafit.movil.feature.coach.presentacion.CoachEstado.Companion.MAXIMO_MB
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Coach IA de nutrición: el socio escribe o le habla, puede mostrarle fotos de su comida o PDF, y la IA responde según
 * su objetivo y los cuidados de sus resultados (y en voz alta). La conversación vive mientras la app está abierta.
 */
@HiltViewModel
class CoachViewModel @Inject constructor(
    private val coach: CoachRepositorio,
    private val lector: LectorArchivos,
    private val grabadora: Grabadora,
    private val voz: Voz,
    sesion: SesionRepositorio,
) : ViewModel() {

    private val _estado = MutableStateFlow(inicial(sesion.estado.value))
    val estado: StateFlow<CoachEstado> = _estado.asStateFlow()

    /** Clave del mensaje que suena (null: ninguno). */
    val leyendo: StateFlow<Int?> = voz.leyendo
    val vozDisponible: StateFlow<Boolean> = voz.disponible
    val voces: StateFlow<List<OpcionVoz>> = voz.opciones
    val vozElegida: StateFlow<String?> = voz.elegida

    private var grabacion: Job? = null

    init {
        saludar()
    }

    /** El coach saluda en voz alta al abrir una conversación nueva (cuando la voz del celular ya cargó). */
    private fun saludar() {
        viewModelScope.launch {
            voz.disponible.first { it }
            if (_estado.value.mensajes.isEmpty()) voz.leer(_estado.value.saludo, CLAVE_SALUDO)
        }
    }

    fun escribir(valor: String) = _estado.update {
        val texto = valor.take(LARGO_MAXIMO)
        it.copy(texto = texto, porVoz = it.porVoz && texto.isNotBlank())
    }

    fun enviar(pregunta: String = _estado.value.texto) {
        val actual = _estado.value
        val limpia = pregunta.trim().take(LARGO_MAXIMO)
        val adjuntos = actual.pendientes
        if (actual.ocupado || (limpia.isEmpty() && adjuntos.isEmpty())) return
        val hablado = actual.porVoz && limpia.isNotEmpty()
        voz.callar()
        val propio = MensajeCoach(delSocio = true, texto = limpia, adjuntos = adjuntos.map { it.nombre }, porVoz = hablado)
        val anteriores = actual.mensajes
        val conversacion = anteriores + propio
        _estado.update { it.copy(mensajes = conversacion, texto = "", pendientes = emptyList(), porVoz = false, error = null, pensando = true) }
        viewModelScope.launch {
            when (val resultado = coach.responder(conversacion.takeLast(MENSAJES_DE_CONTEXTO), adjuntos, actual.modelo)) {
                is Resultado.Exito -> {
                    val final = conversacion + MensajeCoach(delSocio = false, texto = resultado.valor)
                    _estado.update { it.copy(mensajes = final, pensando = false) }
                    // El coach siempre responde también en voz alta
                    voz.leer(resultado.valor, final.lastIndex)
                }
                // El mensaje vuelve a la caja para que lo reintente
                is Resultado.Fallo -> _estado.update {
                    it.copy(
                        mensajes = anteriores,
                        texto = limpia,
                        pendientes = adjuntos,
                        porVoz = hablado,
                        pensando = false,
                        error = resultado.error.errores.values.firstOrNull()?.firstOrNull() ?: resultado.error.mensaje,
                    )
                }
            }
        }
    }

    /** Recibe lo que eligió en el selector del sistema (sus referencias); la plataforma los lee. */
    fun adjuntar(referencias: List<String>) {
        if (referencias.isEmpty()) return
        viewModelScope.launch {
            val nuevos = lector.leer(referencias)
            val revision = revisar(_estado.value.pendientes, nuevos)
            _estado.update {
                if (revision != null) it.copy(error = revision) else it.copy(error = null, pendientes = it.pendientes + nuevos)
            }
        }
    }

    fun quitar(indice: Int) = _estado.update { it.copy(pendientes = it.pendientes.filterIndexed { posicion, _ -> posicion != indice }) }

    fun nuevaConversacion() {
        voz.callar()
        _estado.update { it.copy(mensajes = emptyList(), pendientes = emptyList(), error = null) }
        saludar()
    }

    fun elegirModelo(modelo: ModeloCoach) {
        coach.modelo = modelo
        _estado.update { it.copy(modelo = modelo) }
    }

    // Voz

    fun escuchar(texto: String, clave: Int) {
        if (leyendo.value == clave) voz.callar() else voz.leer(texto, clave)
    }

    fun callar() = voz.callar()

    fun elegirVoz(nombre: String) = voz.elegir(nombre)

    /** El permiso del micrófono ya lo dio: empieza a dictar. */
    fun dictar() {
        if (_estado.value.ocupado || grabacion?.isActive == true) return
        voz.callar()
        _estado.update { it.copy(error = null, grabando = true, segundos = 0) }
        grabacion = viewModelScope.launch {
            grabadora.grabar(MAXIMO_AUDIO_SEGUNDOS)
                .catch { _estado.update { it.copy(error = "No se pudo usar el micrófono. Revisa el permiso e inténtalo de nuevo.") } }
                .collect { paso ->
                    when (paso) {
                        is Grabacion.EnCurso -> _estado.update { it.copy(segundos = paso.segundos, niveles = paso.niveles) }
                        is Grabacion.Lista -> transcribir(paso.wav)
                    }
                }
            _estado.update { it.copy(grabando = false, niveles = List(CoachEstado.PUNTOS_VOZ) { 0f }) }
        }
    }

    fun sinPermisoMicrofono() = _estado.update { it.copy(error = "Permite el micrófono para dictarle al coach.") }

    /** La flecha termina el dictado: el texto queda en la caja (no se envía). */
    fun terminarDictado() = grabadora.terminar()

    fun descartarDictado() {
        grabacion?.cancel()
        _estado.update { it.copy(grabando = false, niveles = List(CoachEstado.PUNTOS_VOZ) { 0f }) }
    }

    /** Lo que dictó queda escrito en su caja (al final de lo que ya tenía) para que lo revise y lo envíe. */
    private suspend fun transcribir(audio: ByteArray) {
        _estado.update { it.copy(grabando = false, transcribiendo = true, error = null) }
        when (val resultado = coach.transcribir(audio)) {
            is Resultado.Exito -> _estado.update {
                val texto = listOf(it.texto.trim(), resultado.valor).filter(String::isNotBlank).joinToString(" ").take(LARGO_MAXIMO)
                it.copy(texto = texto, porVoz = true, transcribiendo = false)
            }
            is Resultado.Fallo -> _estado.update { it.copy(transcribiendo = false, error = resultado.error.mensaje) }
        }
    }

    override fun onCleared() {
        voz.callar()
    }

    private fun inicial(sesion: EstadoSesion): CoachEstado {
        val socio = (sesion as? EstadoSesion.Conectado)?.socio
        val nombre = socio?.nombres?.trim()?.substringBefore(' ').orEmpty()
        val iniciales = socio?.let { "${it.nombres.trim().take(1)}${it.apellidos.trim().take(1)}".uppercase() }.orEmpty().ifEmpty { "?" }
        return CoachEstado(
            modelo = coach.modelo,
            iniciales = iniciales,
            saludo = "¡Hola${if (nombre.isNotEmpty()) ", $nombre" else ""}! Soy tu coach de nutrición. Cuéntame qué quieres comer " +
                "o qué objetivo tienes y te propongo ideas que cuiden tu salud.",
        )
    }

    /** Revisa los archivos elegidos: null si se pueden enviar, o el motivo por el que no. */
    private fun revisar(actuales: List<ArchivoLocal>, nuevos: List<ArchivoLocal>): String? {
        if (actuales.size + nuevos.size > MAXIMO_ADJUNTOS) return "Adjunta como máximo $MAXIMO_ADJUNTOS archivos por mensaje."
        nuevos.firstOrNull { it.tipo !in TIPOS_ADJUNTO }?.let { return "«${it.nombre}» no es una foto (JPG, PNG o WebP) ni un PDF." }
        nuevos.firstOrNull { it.contenido.size > MAXIMO_MB * BYTES_MB }?.let { return "«${it.nombre}» pesa más de $MAXIMO_MB MB." }
        return null
    }

    private companion object {
        /** Cuántos mensajes recientes se le envían como contexto. */
        const val MENSAJES_DE_CONTEXTO = 20
        const val BYTES_MB = 1024 * 1024
        val TIPOS_ADJUNTO = setOf("image/jpeg", "image/png", "image/webp", "application/pdf")
    }
}
