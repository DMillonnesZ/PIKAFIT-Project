package com.pikafit.movil.feature.acceso.presentacion.iniciarsesion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pikafit.movil.core.dominio.error.CodigosError
import com.pikafit.movil.core.dominio.error.ErrorDominio
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.EstadoSesion
import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio
import com.pikafit.movil.core.dominio.validacion.Validaciones
import com.pikafit.movil.core.ui.plataforma.EleccionGoogle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Inicio de sesión con correo y contraseña o con Google. No navega: al abrirse la sesión, la navegación de la app
 * lleva al socio a su inicio por sí sola. No conoce Context: el selector de Google lo muestra la pantalla.
 */
@HiltViewModel
class IniciarSesionViewModel @Inject constructor(private val sesion: SesionRepositorio) : ViewModel() {

    private val _estado = MutableStateFlow(
        IniciarSesionEstado(sesionVencida = (sesion.estado.value as? EstadoSesion.SinSesion)?.vencida == true),
    )
    val estado: StateFlow<IniciarSesionEstado> = _estado.asStateFlow()

    fun cambiarCorreo(valor: String) = _estado.update { it.copy(correo = valor, error = it.error.sinErrorDeCampo()) }

    fun cambiarContrasena(valor: String) =
        _estado.update { it.copy(contrasena = valor, error = it.error.sinErrorDeCampo()) }

    fun enviar() {
        val actual = _estado.value
        if (actual.ocupado) return
        if (Validaciones.correo(actual.correo) != null || Validaciones.contrasena(actual.contrasena) != null) {
            _estado.update { it.copy(intentado = true, error = null, sacudir = it.sacudir + 1) }
            return
        }
        _estado.update { it.copy(intentado = true, cargando = true, error = null) }
        viewModelScope.launch {
            when (val resultado = sesion.iniciarSesion(actual.correo, actual.contrasena)) {
                is Resultado.Exito -> _estado.update { it.copy(cargando = false) }
                is Resultado.Fallo -> _estado.update {
                    it.copy(
                        cargando = false,
                        error = resultado.error,
                        // La contraseña se vacía a propósito: no se marca como faltante
                        contrasena = "",
                        intentado = false,
                        sacudir = it.sacudir + 1,
                        intentosFallidos = it.intentosFallidos +
                            if (resultado.error.codigo == CodigosError.CREDENCIALES_INVALIDAS) 1 else 0,
                    )
                }
            }
        }
    }

    /** La pantalla mostró el selector de Google y trae lo que eligió el socio. */
    fun entrarConGoogle(eleccion: EleccionGoogle) {
        when (eleccion) {
            EleccionGoogle.Cancelada -> _estado.update { it.copy(conGoogle = false) }
            is EleccionGoogle.Fallida -> _estado.update {
                it.copy(conGoogle = false, error = ErrorDominio(0, CodigosError.ERROR_DESCONOCIDO, eleccion.mensaje))
            }
            is EleccionGoogle.Elegida -> viewModelScope.launch {
                when (val resultado = sesion.iniciarConGoogle(eleccion.idToken)) {
                    is Resultado.Exito -> _estado.update { it.copy(conGoogle = false) }
                    is Resultado.Fallo -> _estado.update {
                        when (resultado.error.codigo) {
                            CodigosError.CUENTA_NO_ACTIVADA ->
                                it.copy(conGoogle = false, aviso = AvisoAcceso.Activar(eleccion.correo))
                            CodigosError.NO_REGISTRADO -> it.copy(conGoogle = false, aviso = AvisoAcceso.NoSocio)
                            else -> it.copy(conGoogle = false, error = resultado.error, sacudir = it.sacudir + 1)
                        }
                    }
                }
            }
        }
    }

    /** Se abrió el selector de Google: los botones quedan deshabilitados hasta que vuelva. */
    fun empezarConGoogle() = _estado.update { it.copy(conGoogle = true, error = null) }

    fun cerrarAviso() = _estado.update { it.copy(aviso = null) }

    /** Al corregir un campo, el error del back sobre ese campo deja de tener sentido. */
    private fun ErrorDominio?.sinErrorDeCampo(): ErrorDominio? =
        this?.takeIf { it.codigo != CodigosError.DATOS_INVALIDOS }
}
