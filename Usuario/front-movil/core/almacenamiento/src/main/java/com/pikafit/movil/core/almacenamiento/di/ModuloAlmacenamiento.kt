package com.pikafit.movil.core.almacenamiento.di

import com.pikafit.movil.core.almacenamiento.MarcaAvisosPreferencias
import com.pikafit.movil.core.almacenamiento.PreferenciasCoachLocales
import com.pikafit.movil.core.almacenamiento.TokensCifrados
import com.pikafit.movil.core.datos.local.MarcaAvisos
import com.pikafit.movil.core.datos.local.PreferenciasCoach
import com.pikafit.movil.core.red.FuenteTokens
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Dónde se guarda cada cosa en el celular. Cambiar el almacenamiento es cambiar estas líneas. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class ModuloAlmacenamiento {

    @Binds
    abstract fun tokens(implementacion: TokensCifrados): FuenteTokens

    @Binds
    abstract fun marcaAvisos(implementacion: MarcaAvisosPreferencias): MarcaAvisos

    @Binds
    abstract fun preferenciasCoach(implementacion: PreferenciasCoachLocales): PreferenciasCoach
}
