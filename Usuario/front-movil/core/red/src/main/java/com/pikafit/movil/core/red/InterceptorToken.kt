package com.pikafit.movil.core.red

import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import retrofit2.Invocation

/** Adjunta el token de acceso a cada petición, salvo a las marcadas con @Publica. */
internal class InterceptorToken(private val tokens: FuenteTokens) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val peticion = chain.request()
        val token = tokens.acceso
        if (token == null || peticion.esPublica()) return chain.proceed(peticion)
        return chain.proceed(peticion.newBuilder().header(CABECERA, "Bearer $token").build())
    }

    companion object {
        const val CABECERA = "Authorization"
    }
}

internal fun Request.esPublica(): Boolean =
    tag(Invocation::class.java)?.method()?.isAnnotationPresent(Publica::class.java) == true
