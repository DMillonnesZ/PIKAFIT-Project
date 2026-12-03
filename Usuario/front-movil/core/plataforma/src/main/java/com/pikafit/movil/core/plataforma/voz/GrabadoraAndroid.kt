package com.pikafit.movil.core.plataforma.voz

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.pikafit.movil.core.dominio.plataforma.Grabacion
import com.pikafit.movil.core.dominio.plataforma.Grabadora
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import kotlin.math.sqrt

/**
 * Graba con el micrófono en PCM de 16 bits a 16 kHz y mono (lo que espera la transcripción del back) y lo entrega como
 * WAV, como la web. Cada décima de segundo emite el tiempo y la línea de puntos que sigue la voz.
 */
internal class GrabadoraAndroid @Inject constructor() : Grabadora {

    @Volatile
    private var terminada = false

    // El permiso del micrófono lo pide la pantalla antes de grabar; sin él, AudioRecord falla y la grabación avisa
    @SuppressLint("MissingPermission")
    override fun grabar(maximoSegundos: Int): Flow<Grabacion> = flow {
        terminada = false
        val minimo = AudioRecord.getMinBufferSize(FRECUENCIA, CANAL, FORMATO)
        val grabador = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, FRECUENCIA, CANAL, FORMATO, maxOf(minimo, BLOQUE * 2))
        check(grabador.state == AudioRecord.STATE_INITIALIZED) { "No se pudo usar el micrófono." }
        val pcm = ByteArrayOutputStream()
        val bloque = ShortArray(BLOQUE)
        val niveles = ArrayDeque(List(PUNTOS) { 0f })
        var muestras = 0L
        try {
            grabador.startRecording()
            while (currentCoroutineContext().isActive && !terminada && muestras < maximoSegundos.toLong() * FRECUENCIA) {
                val leidas = grabador.read(bloque, 0, bloque.size)
                if (leidas <= 0) continue
                val bytes = ByteBuffer.allocate(leidas * 2).order(ByteOrder.LITTLE_ENDIAN)
                var suma = 0.0
                for (indice in 0 until leidas) {
                    bytes.putShort(bloque[indice])
                    val valor = bloque[indice] / MAXIMO
                    suma += valor * valor
                }
                pcm.write(bytes.array())
                muestras += leidas
                niveles.removeFirst()
                niveles.addLast((sqrt(suma / leidas) * AMPLIFICAR).toFloat().coerceIn(0f, 1f))
                emit(Grabacion.EnCurso((muestras / FRECUENCIA).toInt(), niveles.toList()))
            }
        } finally {
            if (grabador.recordingState == AudioRecord.RECORDSTATE_RECORDING) grabador.stop()
            grabador.release()
        }
        // Terminó (lo pidió o llegó al minuto): se entrega el audio; si se canceló, no llega aquí
        if (currentCoroutineContext().isActive) emit(Grabacion.Lista(wav(pcm.toByteArray())))
    }.flowOn(Dispatchers.IO)

    override fun terminar() {
        terminada = true
    }

    /** Cabecera RIFF de 44 bytes y las muestras en PCM de 16 bits. */
    private fun wav(pcm: ByteArray): ByteArray {
        val cabecera = ByteBuffer.allocate(CABECERA).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(CABECERA - 8 + pcm.size)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1) // PCM
            putShort(1) // mono
            putInt(FRECUENCIA)
            putInt(FRECUENCIA * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(pcm.size)
        }
        return cabecera.array() + pcm
    }

    private companion object {
        const val FRECUENCIA = 16_000
        const val CANAL = AudioFormat.CHANNEL_IN_MONO
        const val FORMATO = AudioFormat.ENCODING_PCM_16BIT
        /** Una décima de segundo de muestras. */
        const val BLOQUE = FRECUENCIA / 10
        const val PUNTOS = 40
        const val MAXIMO = 32_768.0
        const val AMPLIFICAR = 4.0
        const val CABECERA = 44
    }
}
