package com.pikafit.movil.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.pikafit.movil.core.dominio.modelo.EstadoSesion
import com.pikafit.movil.core.ui.componentes.BarraSocio
import com.pikafit.movil.core.ui.componentes.PantallaCarga
import com.pikafit.movil.core.ui.componentes.PantallaSinRespuesta
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.feature.acceso.ui.componentes.FondoAcceso
import com.pikafit.movil.navegacion.PikaFitNavHost

/**
 * Raíz de la UI: mientras se recupera la sesión, la carga; si el servidor no respondió, "Reintentar"; si no, el
 * Scaffold único de la app con el NavHost dentro: con sesión, la barra superior del socio (logo y apagar); la barra
 * de secciones del espacio se agrega aquí.
 */
@Composable
fun PikaFitAppUi(viewModel: EstadoAppViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    when (val actual = estado) {
        EstadoSesion.Verificando -> PantallaCarga(mensaje = "Recuperando tu sesión…")
        is EstadoSesion.SinRespuesta ->
            PantallaSinRespuesta(mensaje = actual.error.mensaje, onReintentar = viewModel::reintentar)
        is EstadoSesion.SinSesion, is EstadoSesion.Conectado -> {
            val conectado = actual is EstadoSesion.Conectado
            val navegador = rememberNavController()
            val saliendo by viewModel.saliendo.collectAsStateWithLifecycle()
            Scaffold(
                containerColor = Colores.Fondo,
                topBar = { if (conectado) BarraSocio(saliendo = saliendo, onCerrarSesion = viewModel::cerrarSesion) },
            ) { relleno ->
                Box(modifier = Modifier.fillMaxSize()) {
                    // Sin sesión: la escena fija del acceso va detrás y solo cambia el formulario de cada pantalla
                    if (!conectado) FondoAcceso()
                    PikaFitNavHost(navegador = navegador, conectado = conectado, relleno = relleno)
                }
            }
            if (conectado) PermisosSocio()
        }
    }
}
