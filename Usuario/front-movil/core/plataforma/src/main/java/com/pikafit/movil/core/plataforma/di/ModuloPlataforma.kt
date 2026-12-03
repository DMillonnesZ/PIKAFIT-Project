package com.pikafit.movil.core.plataforma.di

import com.pikafit.movil.core.plataforma.google.SelectorGoogleCredenciales
import com.pikafit.movil.core.ui.plataforma.SelectorCuentaGoogle
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Implementación de Android detrás de cada contrato de la plataforma. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class ModuloPlataforma {

    @Binds
    abstract fun selectorGoogle(implementacion: SelectorGoogleCredenciales): SelectorCuentaGoogle
}
