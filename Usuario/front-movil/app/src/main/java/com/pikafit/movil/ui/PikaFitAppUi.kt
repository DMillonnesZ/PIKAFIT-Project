package com.pikafit.movil.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.pikafit.movil.core.dominio.modelo.EstadoSesion
import com.pikafit.movil.core.navegacion.Clinicas
import com.pikafit.movil.core.navegacion.GrafoEspacio
import com.pikafit.movil.core.ui.componentes.BarraSocio
import com.pikafit.movil.core.ui.componentes.PantallaCarga
import com.pikafit.movil.core.ui.componentes.PantallaSinRespuesta
import com.pikafit.movil.core.ui.componentes.TransicionPixeles
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.feature.acceso.ui.componentes.FondoAcceso
import com.pikafit.movil.navegacion.BarraEspacio
import com.pikafit.movil.navegacion.PikaFitNavHost
import com.pikafit.movil.navegacion.enEspacio

/**
 * Raíz de la UI: mientras se recupera la sesión, la carga; si el servidor no respondió, "Reintentar"; si no, el
 * Scaffold único de la app con el NavHost dentro: con sesión, la barra superior del socio (logo y apagar) y, en el
 * espacio del socio, la barra de secciones abajo.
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
            val entrada by navegador.currentBackStackEntryAsState()
            val enEspacio = conectado && entrada?.destination.enEspacio()
            // "Continuar" con el chequeo completo: la pantalla se tapa en pixeles y se destapa en el espacio
            var alEspacio by rememberSaveable { mutableStateOf(false) }
            Scaffold(
                containerColor = Colores.Fondo,
                topBar = { if (conectado) BarraSocio(saliendo = saliendo, onCerrarSesion = viewModel::cerrarSesion) },
                bottomBar = { if (enEspacio) BarraEspacio(navegador) },
            ) { relleno ->
                Box(modifier = Modifier.fillMaxSize()) {
                    // Sin sesión: la escena fija del acceso va detrás y solo cambia el formulario de cada pantalla
                    if (!conectado) FondoAcceso()
                    PikaFitNavHost(
                        navegador = navegador,
                        conectado = conectado,
                        relleno = relleno,
                        chequeoCompleto = (actual as? EstadoSesion.Conectado)?.socio?.chequeoCompleto == true,
                        onIrAlEspacio = { alEspacio = true },
                    )
                }
            }
            if (alEspacio) {
                TransicionPixeles(
                    onCubierta = { navegador.navigate(GrafoEspacio) { popUpTo<Clinicas> { inclusive = true } } },
                    onTerminar = { alEspacio = false },
                )
            }
            if (conectado) PermisosSocio()
        }
    }
}
