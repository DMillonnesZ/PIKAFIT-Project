package com.pikafit.movil.core.dominio.repositorio

import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.ArchivoLocal
import com.pikafit.movil.core.dominio.modelo.MensajeCoach
import com.pikafit.movil.core.dominio.modelo.ModeloCoach

/** Coach IA de nutrición: responde según su objetivo y los cuidados de sus resultados (lo arma el back). */
interface CoachRepositorio {

    /** El modelo que eligió la última vez (se recuerda en el celular). */
    var modelo: ModeloCoach

    /** La conversación reciente (el último mensaje es suyo) con sus fotos o PDF; devuelve la respuesta del coach. */
    suspend fun responder(
        conversacion: List<MensajeCoach>,
        adjuntos: List<ArchivoLocal>,
        modelo: ModeloCoach,
    ): Resultado<String>

    /** Pasa a texto lo que dictó (WAV) para que lo revise antes de enviarlo. */
    suspend fun transcribir(audio: ByteArray): Resultado<String>
}
