package com.pikafit.movil.core.red

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * El cliente de la API, uno solo para toda la app: token en cada petición, renovación ante un 401 y JSON del back.
 * En debug registra solo la línea de cada petición (nunca cuerpos ni tokens).
 */
@Singleton
class ClienteApi @Inject constructor(
    configuracion: ConfiguracionRed,
    tokens: FuenteTokens,
    eventos: EventosSesion,
    json: Json,
) {
    private val base: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .apply {
            if (configuracion.depurar) {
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
        .addInterceptor(InterceptorEspera())
        .authenticator(
            AutenticadorRenovacion(
                tokens = tokens,
                eventos = eventos,
                json = json,
                urlRenovacion = configuracion.urlBack + RutasApi.BASE + RutasApi.RENOVACION,
                clienteSinAutenticador = base,
            ),
        )
        .build()

    val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(configuracion.urlBack + RutasApi.BASE)
        .client(http)
        .addConverterFactory(json.asConverterFactory("application/json; charset=UTF-8".toMediaType()))
        .build()

    /** Crea la implementación de una interfaz de la API (AuthApi, SesionApi…). */
    inline fun <reified T> crear(): T = retrofit.create(T::class.java)
}
