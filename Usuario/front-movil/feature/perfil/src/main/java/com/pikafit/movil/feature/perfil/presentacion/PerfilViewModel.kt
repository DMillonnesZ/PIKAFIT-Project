package com.pikafit.movil.feature.perfil.presentacion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pikafit.movil.core.dominio.error.Resultado
import com.pikafit.movil.core.dominio.modelo.CambiosPerfil
import com.pikafit.movil.core.dominio.plataforma.ProcesadorFotos
import com.pikafit.movil.core.dominio.repositorio.PerfilRepositorio
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Perfil del socio. Nombres, correo, sede y membresía los registra el panel (solo se ven); él cambia su teléfono, su
 * ficha (nacimiento, peso, altura, objetivo y alergias, que la IA usa para cuidarlo), su foto y su contraseña.
 */
@HiltViewModel
class PerfilViewModel @Inject constructor(
    private val perfiles: PerfilRepositorio,
    private val fotos: ProcesadorFotos,
) : ViewModel() {

    private val _estado = MutableStateFlow(PerfilEstado())
    val estado: StateFlow<PerfilEstado> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            when (val resultado = perfiles.obtener()) {
                is Resultado.Exito -> _estado.update { it.copy(perfil = resultado.valor, formulario = Formulario.de(resultado.valor)) }
                is Resultado.Fallo -> _estado.update { it.copy(error = resultado.error.mensaje) }
            }
        }
    }

    fun cambiar(cambio: (Formulario) -> Formulario) = _estado.update { it.copy(formulario = cambio(it.formulario), errorBack = null) }

    fun guardar() {
        val actual = _estado.value
        _estado.update { it.copy(intentado = true) }
        if (_estado.value.revision.isNotEmpty() || actual.guardado != EstadoGuardado.Listo) return
        val formulario = actual.formulario
        _estado.update { it.copy(guardado = EstadoGuardado.Guardando, errorBack = null) }
        viewModelScope.launch {
            val pausa = async { delay(CARGA_MINIMA_MS) }
            val resultado = perfiles.guardar(
                CambiosPerfil(
                    telefono = formulario.telefono.trim(),
                    fechaNacimiento = formulario.fechaNacimiento.ifBlank { null },
                    pesoKg = formulario.pesoKg.toDoubleOrNull(),
                    alturaCm = formulario.alturaCm.toIntOrNull(),
                    objetivo = formulario.objetivo,
                    alergias = formulario.alergias.trim().ifBlank { null },
                ),
            )
            pausa.await()
            when (resultado) {
                is Resultado.Exito -> {
                    _estado.update {
                        it.copy(perfil = resultado.valor, formulario = Formulario.de(resultado.valor), intentado = false, guardado = EstadoGuardado.Guardado)
                    }
                    delay(DURACION_CHECK_MS)
                    _estado.update { it.copy(guardado = EstadoGuardado.Listo) }
                }
                is Resultado.Fallo -> _estado.update { it.copy(errorBack = resultado.error, guardado = EstadoGuardado.Listo) }
            }
        }
    }

    /** Recibe la foto elegida (su referencia); la plataforma la recorta y la reduce antes de subirla. */
    fun subirFoto(referencia: String) {
        if (_estado.value.subiendoFoto) return
        _estado.update { it.copy(subiendoFoto = true, errorFoto = null) }
        viewModelScope.launch {
            val foto = fotos.reducir(referencia)
            if (foto == null) {
                _estado.update { it.copy(subiendoFoto = false, errorFoto = "No se pudo leer esa foto. Prueba con otra.") }
                return@launch
            }
            when (val resultado = perfiles.subirFoto(foto)) {
                is Resultado.Exito -> {
                    _estado.update { it.copy(perfil = resultado.valor, subiendoFoto = false, fotoLista = true) }
                    delay(DURACION_CHECK_MS)
                    _estado.update { it.copy(fotoLista = false) }
                }
                is Resultado.Fallo -> _estado.update {
                    it.copy(subiendoFoto = false, errorFoto = resultado.error.errorDe("foto") ?: resultado.error.mensaje)
                }
            }
        }
    }

    fun quitarFoto() {
        if (_estado.value.subiendoFoto) return
        _estado.update { it.copy(subiendoFoto = true, errorFoto = null) }
        viewModelScope.launch {
            when (val resultado = perfiles.quitarFoto()) {
                is Resultado.Exito -> _estado.update { it.copy(perfil = resultado.valor, subiendoFoto = false) }
                is Resultado.Fallo -> _estado.update { it.copy(subiendoFoto = false, errorFoto = resultado.error.mensaje) }
            }
        }
    }

    // Contraseña

    fun abrirContrasena() = _estado.update { it.copy(contrasena = FormularioContrasena(abierto = true)) }

    fun cerrarContrasena() = _estado.update { it.copy(contrasena = FormularioContrasena()) }

    fun cambiarContrasena(cambio: (FormularioContrasena) -> FormularioContrasena) =
        _estado.update { it.copy(contrasena = cambio(it.contrasena).copy(errorBack = null)) }

    fun guardarContrasena() {
        val formulario = _estado.value.contrasena.copy(intentado = true, errorBack = null)
        _estado.update { it.copy(contrasena = formulario) }
        if (formulario.errorActual != null || formulario.errorNueva != null || formulario.errorConfirmacion != null) return
        if (formulario.guardado != EstadoGuardado.Listo) return
        _estado.update { it.copy(contrasena = it.contrasena.copy(guardado = EstadoGuardado.Guardando)) }
        viewModelScope.launch {
            val pausa = async { delay(CARGA_MINIMA_MS) }
            val resultado = perfiles.cambiarContrasena(formulario.actual, formulario.nueva)
            pausa.await()
            when (resultado) {
                is Resultado.Exito -> {
                    _estado.update { it.copy(contrasena = it.contrasena.copy(guardado = EstadoGuardado.Guardado)) }
                    // El check se ve un momento antes de cerrar el formulario
                    delay(DURACION_CHECK_MS)
                    cerrarContrasena()
                }
                is Resultado.Fallo -> _estado.update {
                    it.copy(contrasena = it.contrasena.copy(errorBack = resultado.error, guardado = EstadoGuardado.Listo))
                }
            }
        }
    }

    private companion object {
        /** El círculo de cargando se ve al menos esto, aunque el servidor responda al instante. */
        const val CARGA_MINIMA_MS = 800L
        /** Cuánto se queda el check de "Guardado" antes de volver al botón. */
        const val DURACION_CHECK_MS = 2_200L
    }
}
