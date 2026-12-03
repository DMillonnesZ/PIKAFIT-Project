package com.pikafit.movil.core.red

import okhttp3.Interceptor
import okhttp3.Response
import retrofit2.Invocation
import java.util.concurrent.TimeUnit

/**
 * Marca una llamada de la API que tarda más de lo normal (la IA puede demorar hasta un minuto): espera esos segundos
 * a la respuesta en vez de los 30 de siempre.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class EsperaLarga(val segundos: Int)

/** Aplica @EsperaLarga a la petición que la lleva. */
internal class InterceptorEspera : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val espera = chain.request().tag(Invocation::class.java)?.method()?.getAnnotation(EsperaLarga::class.java)
            ?: return chain.proceed(chain.request())
        return chain.withReadTimeout(espera.segundos, TimeUnit.SECONDS).proceed(chain.request())
    }
}
