package com.pikafit.movil.ui

import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import com.pikafit.movil.core.dominio.modelo.EstadoSesion
import com.pikafit.movil.core.ui.componentes.PantallaCarga
import com.pikafit.movil.core.ui.componentes.PantallaSinRespuesta
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.di.ContenedorApp
import com.pikafit.movil.navegacion.PikaFitNavHost

/**
 * Raíz de la UI: mientras se recupera la sesión, la carga; si el servidor no respondió, "Reintentar"; si no, el
 * Scaffold único de la app con el NavHost dentro (la barra de secciones del espacio se agrega aquí).
 */
@Composable
fun PikaFitAppUi(contenedor: ContenedorApp) {
    val viewModel: EstadoAppViewModel = viewModel(factory = EstadoAppViewModelFactory(contenedor.sesion))
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    when (val actual = estado) {
        EstadoSesion.Verificando -> PantallaCarga(mensaje = "Recuperando tu sesión…")
        is EstadoSesion.SinRespuesta ->
            PantallaSinRespuesta(mensaje = actual.error.mensaje, onReintentar = viewModel::reintentar)
        is EstadoSesion.SinSesion, is EstadoSesion.Conectado -> {
            val conectado = actual is EstadoSesion.Conectado
            val navegador = rememberNavController()
            Scaffold(containerColor = Colores.Fondo) { relleno ->
                PikaFitNavHost(navegador = navegador, contenedor = contenedor, conectado = conectado, relleno = relleno)
            }
            if (conectado) PermisoAvisos()
        }
    }
}
