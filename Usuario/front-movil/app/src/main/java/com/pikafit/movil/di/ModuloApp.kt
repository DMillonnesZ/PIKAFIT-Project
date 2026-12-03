package com.pikafit.movil.di

import com.pikafit.movil.BuildConfig
import com.pikafit.movil.core.plataforma.google.ConfiguracionGoogle
import com.pikafit.movil.core.red.ConfiguracionRed
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Lo único que la app le entrega al resto: sus valores de compilación (url del back, modo depuración y el ID de
 * cliente de Google, que salen de local.properties). Los repositorios, la red y el almacenamiento los arma Hilt con
 * los módulos de cada capa.
 */
@Module
@InstallIn(SingletonComponent::class)
object ModuloApp {

    @Provides
    fun configuracionRed(): ConfiguracionRed =
        ConfiguracionRed(urlBack = BuildConfig.API_BASE_URL, depurar = BuildConfig.DEBUG)

    @Provides
    fun configuracionGoogle(): ConfiguracionGoogle = ConfiguracionGoogle(idClienteWeb = BuildConfig.GOOGLE_CLIENTE_WEB)
}
