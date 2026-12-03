package com.pikafit.movil.core.plataforma.voz

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.core.content.edit
import com.pikafit.movil.core.dominio.plataforma.OpcionVoz
import com.pikafit.movil.core.dominio.plataforma.Voz
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Las voces en español del celular (TextToSpeech), como useVoz de la web: elige las tres mejores (primero las de
 * Latinoamérica), lee un poco más rápido que lo normal y por frases, y recuerda la que eligió el socio.
 */
@Singleton
internal class VozAndroid @Inject constructor(@ApplicationContext contexto: Context) : Voz {

    private val preferencias = contexto.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)
    private val _disponible = MutableStateFlow(false)
    private val _leyendo = MutableStateFlow<Int?>(null)
    private val _opciones = MutableStateFlow<List<OpcionVoz>>(emptyList())
    private val _elegida = MutableStateFlow(preferencias.getString(ELEGIDA, null))
    override val disponible: StateFlow<Boolean> = _disponible.asStateFlow()
    override val leyendo: StateFlow<Int?> = _leyendo.asStateFlow()
    override val opciones: StateFlow<List<OpcionVoz>> = _opciones.asStateFlow()
    override val elegida: StateFlow<String?> = _elegida.asStateFlow()

    private var voces: List<Voice> = emptyList()

    /** La última frase de la lectura en curso: cuando termina, ya no se está leyendo nada. */
    @Volatile
    private var ultimaFrase: String? = null

    private val motor: TextToSpeech = TextToSpeech(contexto) { estado ->
        if (estado == TextToSpeech.SUCCESS) preparar()
    }

    private fun preparar() {
        voces = motor.voices.orEmpty()
            .filter { it.locale.language == ESPANOL && !it.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }
            .sortedByDescending(::puntaje)
            .take(OPCIONES)
        _opciones.value = voces.mapIndexed { indice, voz -> OpcionVoz(voz.name, etiqueta(voz, indice)) }
        motor.setSpeechRate(VELOCIDAD)
        aplicar(_elegida.value)
        motor.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
                override fun onStart(id: String?) = Unit

                override fun onDone(id: String?) {
                    if (id != null && id == ultimaFrase) _leyendo.value = null
                }

                @Deprecated("Solo para versiones antiguas de Android")
                override fun onError(id: String?) {
                    _leyendo.value = null
                }

                override fun onError(id: String?, codigo: Int) {
                    _leyendo.value = null
                }
            },
        )
        _disponible.value = voces.isNotEmpty() || motor.isLanguageAvailable(PERU) >= TextToSpeech.LANG_AVAILABLE
    }

    override fun elegir(nombre: String) {
        _elegida.value = nombre
        preferencias.edit { putString(ELEGIDA, nombre) }
        aplicar(nombre)
        leer(PRUEBA, CLAVE_PRUEBA)
    }

    override fun leer(texto: String, clave: Int) {
        if (!_disponible.value) return
        callar()
        val partes = frases(limpiar(texto))
        if (partes.isEmpty()) return
        _leyendo.value = clave
        ultimaFrase = "$clave-${partes.lastIndex}"
        partes.forEachIndexed { indice, parte ->
            motor.speak(parte, TextToSpeech.QUEUE_ADD, null, "$clave-$indice")
        }
    }

    override fun callar() {
        ultimaFrase = null
        motor.stop()
        _leyendo.value = null
    }

    private fun aplicar(nombre: String?) {
        val voz = voces.firstOrNull { it.name == nombre } ?: voces.firstOrNull()
        if (voz != null) motor.voice = voz else motor.language = PERU
    }

    /** Las voces de mejor calidad suenan más fluidas; luego las de Latinoamérica. */
    private fun puntaje(voz: Voice): Float {
        val calidad = voz.quality / CALIDAD_BASE
        val latina = if (voz.locale.country in LATINAS) 0.5f else 0f
        val sinInternet = if (voz.isNetworkConnectionRequired) 0f else 0.25f
        return calidad + latina + sinInternet
    }

    private fun etiqueta(voz: Voice, indice: Int): String {
        val pais = voz.locale.getDisplayCountry(ESPANOL_LOCAL).replaceFirstChar { it.uppercase() }
        return if (pais.isBlank()) "Voz ${indice + 1}" else "Voz ${indice + 1} · $pais"
    }

    /** Sin las viñetas ni los asteriscos que no se leen. */
    private fun limpiar(texto: String): String =
        texto.replace(Regex("[•*#_]"), " ").replace(Regex("[ \\t]+"), " ").trim()

    /** Frases cortas: el motor lee mejor (y se puede callar antes) que un texto largo de corrido. */
    private fun frases(texto: String): List<String> {
        val partes = Regex("[^.!?¡¿\\n]+[.!?]*|[¡¿][^.!?\\n]+[.!?]*").findAll(texto).map { it.value.trim() }.filter { it.isNotEmpty() }
        val resultado = mutableListOf<String>()
        partes.forEach { parte ->
            val ultima = resultado.lastOrNull()
            if (ultima != null && ultima.length + parte.length < LARGO_FRASE) {
                resultado[resultado.lastIndex] = "$ultima $parte"
            } else {
                resultado += parte
            }
        }
        return resultado
    }

    private companion object {
        const val ARCHIVO = "voz"
        const val ELEGIDA = "elegida"
        const val ESPANOL = "es"
        const val OPCIONES = 3
        const val VELOCIDAD = 1.15f
        const val LARGO_FRASE = 220
        const val CALIDAD_BASE = 100f
        const val PRUEBA = "¡Hola! Así suena esta voz."
        const val CLAVE_PRUEBA = -2
        val PERU: Locale = Locale.Builder().setLanguage("es").setRegion("PE").build()
        val ESPANOL_LOCAL: Locale = Locale.Builder().setLanguage("es").build()
        val LATINAS = setOf("PE", "US", "MX", "CO", "AR", "CL", "419")
    }
}
