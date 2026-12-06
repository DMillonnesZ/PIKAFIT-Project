package com.pikafit.movil.core.datos.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier
import javax.inject.Singleton

/** Despachador de entrada y salida (red, disco): nunca el hilo principal. Inyectado, así se cambia en las pruebas. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DespachadorIo

/** Alcance que vive lo que vive la app: escucha los avisos de la red (sesión vencida, chequeo pendiente). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AlcanceApp

@Module
@InstallIn(SingletonComponent::class)
object ModuloCorrutinas {

    @Provides
    @DespachadorIo
    fun despachadorIo(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @Singleton
    @AlcanceApp
    fun alcanceApp(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}
