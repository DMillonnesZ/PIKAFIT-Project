package com.pikafit.movil.core.datos.di

import com.pikafit.movil.core.datos.remoto.api.AuthApi
import com.pikafit.movil.core.datos.remoto.api.ClinicasApi
import com.pikafit.movil.core.datos.remoto.api.CoachApi
import com.pikafit.movil.core.datos.remoto.api.ComunicadosApi
import com.pikafit.movil.core.datos.remoto.api.PaseApi
import com.pikafit.movil.core.datos.remoto.api.PerfilApi
import com.pikafit.movil.core.datos.remoto.api.ResultadosApi
import com.pikafit.movil.core.datos.remoto.api.RutinasApi
import com.pikafit.movil.core.datos.remoto.api.SesionApi
import com.pikafit.movil.core.datos.repositorio.AvisosRepositorioImpl
import com.pikafit.movil.core.datos.repositorio.ClinicasRepositorioImpl
import com.pikafit.movil.core.datos.repositorio.CoachRepositorioImpl
import com.pikafit.movil.core.datos.repositorio.ComunicadosRepositorioImpl
import com.pikafit.movil.core.datos.repositorio.CuentaRepositorioImpl
import com.pikafit.movil.core.datos.repositorio.PaseRepositorioImpl
import com.pikafit.movil.core.datos.repositorio.PerfilRepositorioImpl
import com.pikafit.movil.core.datos.repositorio.ResultadosRepositorioImpl
import com.pikafit.movil.core.datos.repositorio.RutinasRepositorioImpl
import com.pikafit.movil.core.datos.repositorio.SesionRepositorioImpl
import com.pikafit.movil.core.dominio.repositorio.AvisosRepositorio
import com.pikafit.movil.core.dominio.repositorio.ClinicasRepositorio
import com.pikafit.movil.core.dominio.repositorio.CoachRepositorio
import com.pikafit.movil.core.dominio.repositorio.ComunicadosRepositorio
import com.pikafit.movil.core.dominio.repositorio.CuentaRepositorio
import com.pikafit.movil.core.dominio.repositorio.PaseRepositorio
import com.pikafit.movil.core.dominio.repositorio.PerfilRepositorio
import com.pikafit.movil.core.dominio.repositorio.ResultadosRepositorio
import com.pikafit.movil.core.dominio.repositorio.RutinasRepositorio
import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio
import com.pikafit.movil.core.red.ClienteApi
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Qué implementación va detrás de cada contrato del dominio. Afuera solo se ven los contratos: si la fuente de los
 * datos cambia (otra API, caché local, otra base), se cambia aquí y el resto de la app no se entera.
 */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class ModuloDatos {

    @Binds
    abstract fun sesion(implementacion: SesionRepositorioImpl): SesionRepositorio

    @Binds
    abstract fun cuenta(implementacion: CuentaRepositorioImpl): CuentaRepositorio

    @Binds
    abstract fun avisos(implementacion: AvisosRepositorioImpl): AvisosRepositorio

    @Binds
    abstract fun clinicas(implementacion: ClinicasRepositorioImpl): ClinicasRepositorio

    @Binds
    abstract fun resultados(implementacion: ResultadosRepositorioImpl): ResultadosRepositorio

    @Binds
    abstract fun rutinas(implementacion: RutinasRepositorioImpl): RutinasRepositorio

    @Binds
    abstract fun pase(implementacion: PaseRepositorioImpl): PaseRepositorio

    @Binds
    abstract fun comunicados(implementacion: ComunicadosRepositorioImpl): ComunicadosRepositorio

    @Binds
    abstract fun perfil(implementacion: PerfilRepositorioImpl): PerfilRepositorio

    @Binds
    abstract fun coach(implementacion: CoachRepositorioImpl): CoachRepositorio

    companion object {
        @Provides
        @Singleton
        fun authApi(cliente: ClienteApi): AuthApi = cliente.crear()

        @Provides
        @Singleton
        fun sesionApi(cliente: ClienteApi): SesionApi = cliente.crear()

        @Provides
        @Singleton
        fun clinicasApi(cliente: ClienteApi): ClinicasApi = cliente.crear()

        @Provides
        @Singleton
        fun resultadosApi(cliente: ClienteApi): ResultadosApi = cliente.crear()

        @Provides
        @Singleton
        fun rutinasApi(cliente: ClienteApi): RutinasApi = cliente.crear()

        @Provides
        @Singleton
        fun paseApi(cliente: ClienteApi): PaseApi = cliente.crear()

        @Provides
        @Singleton
        fun comunicadosApi(cliente: ClienteApi): ComunicadosApi = cliente.crear()

        @Provides
        @Singleton
        fun perfilApi(cliente: ClienteApi): PerfilApi = cliente.crear()

        @Provides
        @Singleton
        fun coachApi(cliente: ClienteApi): CoachApi = cliente.crear()
    }
}
