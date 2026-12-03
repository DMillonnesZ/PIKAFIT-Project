package com.pikafit.movil.core.datos.repositorio

import com.pikafit.movil.core.datos.di.AlcanceApp
import com.pikafit.movil.core.datos.di.DespachadorIo
import com.pikafit.movil.core.datos.remoto.api.AuthApi
import com.pikafit.movil.core.datos.remoto.api.SesionApi
import com.pikafit.movil.core.datos.remoto.dto.PeticionActivacion
import com.pikafit.movil.core.datos.remoto.dto.PeticionGoogle
import com.pikafit.movil.core.datos.remoto.dto.PeticionInicioSesion
import com.pikafit.movil.core.datos.remoto.dto.PeticionRenovacion
import com.pikafit.movil.core.datos.remoto.dto.SesionDto
import com.pikafit.movil.core.datos.remoto.mapeador.aDominio
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.EstadoSesion
import com.pikafit.movil.core.dominio.modelo.Socio
import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio
import com.pikafit.movil.core.red.EventosSesion
import com.pikafit.movil.core.red.FuenteTokens
import com.pikafit.movil.core.red.Llamada
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * La sesión del socio contra la API de Usuario. Guarda los tokens al abrirla, los borra al cerrarla y escucha a la
 * red: si el token ya no se pudo renovar, la sesión pasa a vencida; si el back cerró el espacio, pide de nuevo los
 * pendientes. Todo el trabajo de red corre en el despachador de entrada y salida.
 */
@Singleton
internal class SesionRepositorioImpl @Inject constructor(
    private val auth: AuthApi,
    private val api: SesionApi,
    private val tokens: FuenteTokens,
    private val llamada: Llamada,
    @param:DespachadorIo private val io: CoroutineDispatcher,
    eventos: EventosSesion,
    @AlcanceApp alcance: CoroutineScope,
) : SesionRepositorio {

    private val _estado = MutableStateFlow<EstadoSesion>(
        if (tokens.renovacion != null) EstadoSesion.Verificando else EstadoSesion.SinSesion(),
    )
    override val estado: StateFlow<EstadoSesion> = _estado.asStateFlow()

    init {
        eventos.vencida.onEach { _estado.value = EstadoSesion.SinSesion(vencida = true) }.launchIn(alcance)
        eventos.chequeoPendiente.onEach { actualizar() }.launchIn(alcance)
    }

    override suspend fun recuperar() {
        if (tokens.renovacion == null) {
            _estado.value = EstadoSesion.SinSesion()
            return
        }
        _estado.value = EstadoSesion.Verificando
        when (val resultado = withContext(io) { llamada { api.estado().aDominio() } }) {
            is Resultado.Exito -> _estado.value = EstadoSesion.Conectado(resultado.valor)
            is Resultado.Fallo -> {
                val error = resultado.error
                if (error.sinRespuesta || error.deServidor) {
                    // El servidor no respondió: la sesión puede seguir siendo válida, se ofrece reintentar
                    _estado.value = EstadoSesion.SinRespuesta(error)
                } else {
                    // Vencida o cuenta desactivada: se borra y va al login
                    tokens.limpiar()
                    _estado.value = EstadoSesion.SinSesion(vencida = error.estado == 401)
                }
            }
        }
    }

    override suspend fun iniciarSesion(correo: String, contrasena: String): Resultado<Socio> =
        abrir { auth.iniciarSesion(PeticionInicioSesion(correo.trim(), contrasena)) }

    override suspend fun iniciarConGoogle(idToken: String): Resultado<Socio> =
        abrir { auth.iniciarConGoogle(PeticionGoogle(idToken)) }

    override suspend fun activar(autorizacion: String, contrasena: String, aceptaTerminos: Boolean): Resultado<Socio> =
        abrir { auth.activar(PeticionActivacion(autorizacion, contrasena, aceptaTerminos)) }

    override suspend fun actualizar(): Resultado<Socio> {
        val resultado = withContext(io) { llamada { api.estado().aDominio() } }
        // Si falla, se queda con lo que ya sabía; una sesión vencida la maneja el aviso de la red
        if (resultado is Resultado.Exito && _estado.value is EstadoSesion.Conectado) {
            _estado.value = EstadoSesion.Conectado(resultado.valor)
        }
        return resultado
    }

    override suspend fun cerrarSesion() {
        val renovacion = tokens.renovacion
        withContext(io) {
            if (renovacion != null) llamada { auth.cerrarSesion(PeticionRenovacion(renovacion)) }
            tokens.limpiar()
        }
        _estado.value = EstadoSesion.SinSesion(cerrada = true)
    }

    /** Guarda los tokens de una sesión recién abierta y la marca como conectada. */
    private suspend fun abrir(peticion: suspend () -> SesionDto): Resultado<Socio> {
        val resultado = withContext(io) {
            llamada {
                val sesion = peticion()
                tokens.guardar(sesion.tokenAcceso, sesion.tokenRenovacion)
                sesion.socio.aDominio()
            }
        }
        if (resultado is Resultado.Exito) _estado.value = EstadoSesion.Conectado(resultado.valor)
        return resultado
    }
}
