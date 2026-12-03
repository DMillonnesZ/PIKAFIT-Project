package com.pikafit.movil.core.red

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Arma el cliente de la API: token en cada petición, renovación ante un 401 y JSON del back. En debug registra solo
 * la línea de cada petición (nunca cuerpos ni tokens).
 *
 * @param urlBack url del back de Usuario con "/" al final (http://10.0.2.2:8080/ en el emulador)
 */
class ClienteApi(
    urlBack: String,
    tokens: FuenteTokens,
    val eventos: EventosSesion,
    depurar: Boolean,
) {
    val json: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val base: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .apply {
            if (depurar) {
                addInterceptor(
                    HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.BASIC
                        redactHeader(InterceptorToken.CABECERA)
                    },
                )
            }
        }
        .build()

    private val http: OkHttpClient = base.newBuilder()
        .addInterceptor(InterceptorToken(tokens))
        .authenticator(AutenticadorRenovacion(tokens, eventos, json, urlBack + RutasApi.BASE + RutasApi.RENOVACION, base))
        .build()

    val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(urlBack + RutasApi.BASE)
        .client(http)
        .addConverterFactory(json.asConverterFactory("application/json; charset=UTF-8".toMediaType()))
        .build()

    /** Crea la implementación de una interfaz de la API (AuthApi, SesionApi…). */
    inline fun <reified T> crear(): T = retrofit.create(T::class.java)
}
