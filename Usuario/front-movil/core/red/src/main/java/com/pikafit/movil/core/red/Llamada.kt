package com.pikafit.movil.core.red

import com.pikafit.movil.core.dominio.error.CodigosError
import com.pikafit.movil.core.dominio.error.ErrorDominio
import com.pikafit.movil.core.dominio.error.MensajesError
import com.pikafit.movil.core.dominio.error.Resultado
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject

/**
 * Ejecuta una llamada a la API y la convierte en Resultado: ningún error de red o de HTTP sale de aquí como
 * excepción. Un 403 CHEQUEO_PENDIENTE además avisa a la sesión.
 */
class Llamada @Inject constructor(private val json: Json, private val eventos: EventosSesion) {

    suspend operator fun <T> invoke(bloque: suspend () -> T): Resultado<T> = try {
        Resultado.Exito(bloque())
    } catch (cancelada: CancellationException) {
        throw cancelada
    } catch (error: HttpException) {
        Resultado.Fallo(desdeHttp(error))
    } catch (error: SocketTimeoutException) {
        Resultado.Fallo(sinRespuesta(CodigosError.TIEMPO_AGOTADO))
    } catch (error: IOException) {
        Resultado.Fallo(sinRespuesta(CodigosError.SIN_CONEXION))
    } catch (error: SerializationException) {
        Resultado.Fallo(ErrorDominio(0, CodigosError.ERROR_DESCONOCIDO, MensajesError.de(CodigosError.ERROR_DESCONOCIDO)))
    }

    private fun sinRespuesta(codigo: String) = ErrorDominio(estado = 0, codigo = codigo, mensaje = MensajesError.de(codigo))

    private fun desdeHttp(error: HttpException): ErrorDominio {
        val respuesta = error.response()
        val reintentarEn = respuesta?.headers()?.get("Retry-After")?.toIntOrNull()
        val cuerpo = respuesta?.errorBody()?.string()?.let { texto ->
            try {
                json.decodeFromString(CuerpoError.serializer(), texto)
            } catch (noEsJson: SerializationException) {
                null
            } catch (noEsJson: IllegalArgumentException) {
                null
            }
        }
        val codigo = cuerpo?.codigo ?: "HTTP_${error.code()}"
        if (codigo == CodigosError.CHEQUEO_PENDIENTE) eventos.chequeoPendiente()
        // En los 5xx nunca se muestra el detalle del servidor
        val delBack = cuerpo?.mensaje
        val mensaje = if (error.code() >= 500 || delBack.isNullOrBlank()) MensajesError.de(codigo) else delBack
        return ErrorDominio(
            estado = error.code(),
            codigo = codigo,
            mensaje = mensaje,
            errores = cuerpo?.errores.orEmpty(),
            reintentarEn = reintentarEn,
        )
    }

    /** ErrorResponse del back: {status, message, codigo, errors}. */
    @Serializable
    private data class CuerpoError(
        val codigo: String? = null,
        @SerialName("message") val mensaje: String? = null,
        @SerialName("errors") val errores: Map<String, List<String>>? = null,
    )
}
