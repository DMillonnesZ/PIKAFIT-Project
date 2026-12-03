package com.pikafit.movil.feature.clinicas.presentacion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pikafit.movil.core.dominio.modelo.EstadoSesion
import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Inicio del socio. Por ahora: su nombre y cerrar sesión (las clínicas cercanas llegan en la siguiente fase). */
@HiltViewModel
class ClinicasViewModel @Inject constructor(private val sesion: SesionRepositorio) : ViewModel() {

    private val cerrando = MutableStateFlow(false)

    val estado: StateFlow<ClinicasEstado> = combine(sesion.estado, cerrando) { actual, enCurso ->
        ClinicasEstado(nombres = (actual as? EstadoSesion.Conectado)?.socio?.nombres.orEmpty(), cerrando = enCurso)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ClinicasEstado())

    /** Al cerrarse, la navegación de la app vuelve al login por sí sola. */
    fun cerrarSesion() {
        if (cerrando.value) return
        cerrando.value = true
        viewModelScope.launch { sesion.cerrarSesion() }
    }
}
