package com.pikafit.movil.di

import android.content.Context
import com.pikafit.movil.BuildConfig
import com.pikafit.movil.core.almacenamiento.MarcaAvisosPreferencias
import com.pikafit.movil.core.almacenamiento.TokensCifrados
import com.pikafit.movil.core.datos.ModuloDatos
import com.pikafit.movil.core.dominio.repositorio.AvisosRepositorio
import com.pikafit.movil.core.dominio.repositorio.CuentaRepositorio
import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio
import com.pikafit.movil.core.plataforma.google.SelectorGoogleCredenciales
import com.pikafit.movil.core.red.ClienteApi
import com.pikafit.movil.core.red.EventosSesion
import com.pikafit.movil.core.ui.plataforma.SelectorCuentaGoogle
import com.pikafit.movil.feature.acceso.di.DependenciasAcceso
import com.pikafit.movil.feature.clinicas.di.DependenciasClinicas
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Contenedor de dependencias de toda la app (inyección por constructor, sin reflexión). Crea una sola vez el cliente
 * HTTP, el almacenamiento y los repositorios, y los comparte: cada sección recibe solo el contrato que pide
 * (DependenciasAcceso, DependenciasClinicas…). Para cambiar una implementación (otra API, otra base) se toca aquí.
 */
class ContenedorApp(contexto: Context) : DependenciasAcceso, DependenciasClinicas {

    /** Vive lo que vive la app: escucha los avisos de la red (sesión vencida, chequeo pendiente). */
    private val alcanceApp = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val tokens = TokensCifrados(contexto)

    private val cliente = ClienteApi(
        urlBack = BuildConfig.API_BASE_URL,
        tokens = tokens,
        eventos = EventosSesion(),
        depurar = BuildConfig.DEBUG,
    )

    private val datos = ModuloDatos(
        cliente = cliente,
        tokens = tokens,
        marcaAvisos = MarcaAvisosPreferencias(contexto),
        io = Dispatchers.IO,
        alcance = alcanceApp,
    )

    override val sesion: SesionRepositorio get() = datos.sesion
    override val cuenta: CuentaRepositorio get() = datos.cuenta
    val avisos: AvisosRepositorio get() = datos.avisos

    val selectorGoogle: SelectorCuentaGoogle = SelectorGoogleCredenciales(BuildConfig.GOOGLE_CLIENTE_WEB)
}
