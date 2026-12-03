package com.pikafit.movil.core.plataforma.di

import com.pikafit.movil.core.dominio.plataforma.Grabadora
import com.pikafit.movil.core.dominio.plataforma.LectorArchivos
import com.pikafit.movil.core.dominio.plataforma.ProcesadorFotos
import com.pikafit.movil.core.dominio.plataforma.Ubicacion
import com.pikafit.movil.core.dominio.plataforma.VisorDocumentos
import com.pikafit.movil.core.dominio.plataforma.Voz
import com.pikafit.movil.core.plataforma.archivos.LectorArchivosAndroid
import com.pikafit.movil.core.plataforma.documentos.VisorDocumentosAndroid
import com.pikafit.movil.core.plataforma.escaner.EscanerQrGoogle
import com.pikafit.movil.core.plataforma.fotos.ProcesadorFotosAndroid
import com.pikafit.movil.core.plataforma.google.SelectorGoogleCredenciales
import com.pikafit.movil.core.plataforma.ubicacion.ActivadorUbicacionGoogle
import com.pikafit.movil.core.plataforma.ubicacion.UbicacionFusionada
import com.pikafit.movil.core.plataforma.voz.GrabadoraAndroid
import com.pikafit.movil.core.plataforma.voz.VozAndroid
import com.pikafit.movil.core.ui.plataforma.ActivadorUbicacion
import com.pikafit.movil.core.ui.plataforma.EscanerCodigo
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

    @Binds
    abstract fun escaner(implementacion: EscanerQrGoogle): EscanerCodigo

    @Binds
    abstract fun ubicacion(implementacion: UbicacionFusionada): Ubicacion

    @Binds
    abstract fun activadorUbicacion(implementacion: ActivadorUbicacionGoogle): ActivadorUbicacion

    @Binds
    abstract fun visorDocumentos(implementacion: VisorDocumentosAndroid): VisorDocumentos

    @Binds
    abstract fun voz(implementacion: VozAndroid): Voz

    @Binds
    abstract fun grabadora(implementacion: GrabadoraAndroid): Grabadora

    @Binds
    abstract fun procesadorFotos(implementacion: ProcesadorFotosAndroid): ProcesadorFotos

    @Binds
    abstract fun lectorArchivos(implementacion: LectorArchivosAndroid): LectorArchivos
}
