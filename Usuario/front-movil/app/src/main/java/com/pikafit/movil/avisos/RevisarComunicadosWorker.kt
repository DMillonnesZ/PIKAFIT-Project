package com.pikafit.movil.avisos

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.pikafit.movil.network.ApiClient
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONException
import org.json.JSONObject

/**
 * Pide al back los comunicados con "Avisar al celular" publicados desde la última revisión y muestra cada uno como
 * notificación del sistema en el canal de su tipo. Sin sesión guardada no hace nada.
 */
class RevisarComunicadosWorker(contexto: Context, parametros: WorkerParameters) :
    CoroutineWorker(contexto, parametros) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val sesion = SesionGuardada(applicationContext)
        val acceso = sesion.tokenAcceso ?: return@withContext Result.success()
        try {
            var respuesta = consultar(acceso, sesion.desde)
            if (respuesta == null) {
                // Venció el token de acceso: se renueva una vez con el de renovación
                val renovado = renovar(sesion) ?: return@withContext Result.success()
                respuesta = consultar(renovado, sesion.desde) ?: return@withContext Result.success()
            }
            val comunicados = respuesta.getJSONArray("comunicados")
            for (indice in 0 until comunicados.length()) {
                val comunicado = comunicados.getJSONObject(indice)
                NotificadorAvisos.mostrar(
                    applicationContext,
                    titulo = comunicado.getString("titulo"),
                    mensaje = comunicado.optString("mensaje"),
                    tipo = comunicado.optString("tipo"),
                    tipoTexto = comunicado.optString("tipo_texto"),
                    identificador = comunicado.optString("identificador"),
                )
            }
            sesion.desde = respuesta.getString("revisado_en")
            Result.success()
        } catch (error: IOException) {
            Result.retry() // sin conexión o el back no respondió: Android lo reintenta más tarde
        } catch (error: JSONException) {
            Result.success() // respuesta inesperada: se vuelve a revisar en la siguiente vuelta
        }
    }

    /** null si el token de acceso ya no sirve (401). */
    private fun consultar(tokenAcceso: String, desde: String?): JSONObject? {
        val url = (ApiClient.baseUrl + RUTA_AVISOS).toHttpUrl().newBuilder()
            .apply { if (desde != null) addQueryParameter("desde", desde) }
            .build()
        val peticion = Request.Builder().url(url).header("Authorization", "Bearer $tokenAcceso").build()
        ApiClient.http.newCall(peticion).execute().use { respuesta ->
            if (respuesta.code == 401) return null
            if (!respuesta.isSuccessful) throw IOException("El back respondió ${respuesta.code}")
            return JSONObject(respuesta.body?.string().orEmpty())
        }
    }

    /** Nuevo token de acceso (y de renovación, que cambia en cada uso); null si la sesión ya se cerró. */
    private fun renovar(sesion: SesionGuardada): String? {
        val renovacion = sesion.tokenRenovacion ?: return null
        val cuerpo = JSONObject().put("token_renovacion", renovacion).toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        val peticion = Request.Builder().url(ApiClient.baseUrl + RUTA_RENOVACION).post(cuerpo).build()
        ApiClient.http.newCall(peticion).execute().use { respuesta ->
            if (!respuesta.isSuccessful) {
                if (respuesta.code in 400..499) sesion.borrar()
                return null
            }
            val sesionNueva = JSONObject(respuesta.body?.string().orEmpty())
            val acceso = sesionNueva.getString("token_acceso")
            sesion.guardar(acceso, sesionNueva.getString("token_renovacion"))
            return acceso
        }
    }

    private companion object {
        const val RUTA_AVISOS = "api/v1/comunicados/avisos"
        const val RUTA_RENOVACION = "api/v1/auth/sesion/renovacion"
    }
}
