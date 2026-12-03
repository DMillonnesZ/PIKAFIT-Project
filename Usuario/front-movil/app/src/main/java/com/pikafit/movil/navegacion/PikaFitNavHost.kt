package com.pikafit.movil.navegacion

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.navigation
import com.pikafit.movil.core.navegacion.Clinicas
import com.pikafit.movil.core.navegacion.GrafoAcceso
import com.pikafit.movil.core.navegacion.GrafoSocio
import com.pikafit.movil.core.ui.tema.Movimiento
import com.pikafit.movil.feature.acceso.navegacion.grafoAcceso
import com.pikafit.movil.feature.clinicas.navegacion.grafoClinicas

/**
 * Solo une los grafos de cada sección: las rutas viven en core:navegacion y cada sección declara sus pantallas en su
 * propio archivo de navegación. GuardaSesion cambia de grafo cuando la sesión se abre o se cierra.
 */
@Composable
fun PikaFitNavHost(
    navegador: NavHostController,
    conectado: Boolean,
    relleno: PaddingValues,
) {
    // El inicio se fija una vez: después los cambios de sesión los hace GuardaSesion sin rearmar el grafo
    val inicio: Any = remember { if (conectado) GrafoSocio else GrafoAcceso }

    NavHost(
        navController = navegador,
        startDestination = inicio,
        // Cada pantalla entra como en la web: desde un poco a la derecha y apareciendo (380 ms)
        enterTransition = { entrar() },
        exitTransition = { salir() },
        popEnterTransition = { entrar() },
        popExitTransition = { salir() },
    ) {
        grafoAcceso(navegador = navegador)
        navigation<GrafoSocio>(startDestination = Clinicas) {
            grafoClinicas(
                navegador = navegador,
                relleno = relleno,
                // El espacio del socio (rutina, resultados, QR…) llega en la siguiente fase
                onIrAlEspacio = {},
            )
        }
    }

    GuardaSesion(navegador = navegador, conectado = conectado)
}

private fun entrar(): EnterTransition =
    slideInHorizontally(tween(Movimiento.PAGINA, easing = Movimiento.CurvaSalida)) { ancho -> ancho / 12 } +
        fadeIn(tween(Movimiento.PAGINA, easing = Movimiento.CurvaSalida))

private fun salir(): ExitTransition = fadeOut(tween(Movimiento.RAPIDA))
