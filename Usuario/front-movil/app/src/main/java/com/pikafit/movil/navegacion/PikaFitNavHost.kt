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
import com.pikafit.movil.core.navegacion.GrafoEspacio
import com.pikafit.movil.core.navegacion.GrafoSocio
import com.pikafit.movil.core.navegacion.Rutina
import com.pikafit.movil.core.ui.tema.Movimiento
import com.pikafit.movil.feature.acceso.navegacion.grafoAcceso
import com.pikafit.movil.feature.clinicas.navegacion.grafoClinicas
import com.pikafit.movil.feature.coach.navegacion.pantallaCoach
import com.pikafit.movil.feature.comunicados.navegacion.pantallaComunicados
import com.pikafit.movil.feature.perfil.navegacion.pantallaPerfil
import com.pikafit.movil.feature.pase.navegacion.pantallaQr
import com.pikafit.movil.feature.resultados.navegacion.pantallaResultados
import com.pikafit.movil.feature.rutina.navegacion.pantallaRutina

/**
 * Solo une los grafos de cada sección: las rutas viven en core:navegacion y cada sección declara sus pantallas en su
 * propio archivo de navegación. GuardaSesion cambia de grafo cuando la sesión se abre o se cierra, y GuardaEspacio
 * saca del espacio del socio a quien ya no tiene el chequeo completo.
 */
@Composable
fun PikaFitNavHost(
    navegador: NavHostController,
    conectado: Boolean,
    relleno: PaddingValues,
    chequeoCompleto: Boolean,
    onIrAlEspacio: () -> Unit,
) {
    // El inicio se fija una vez: después los cambios de sesión los hace GuardaSesion sin rearmar el grafo. Con el
    // chequeo completo la app abre directo en su espacio
    val inicio: Any = remember { if (conectado) GrafoSocio else GrafoAcceso }
    val inicioSocio: Any = remember { if (chequeoCompleto) GrafoEspacio else Clinicas }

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
        navigation<GrafoSocio>(startDestination = inicioSocio) {
            grafoClinicas(navegador = navegador, relleno = relleno, onIrAlEspacio = onIrAlEspacio)
            // Espacio del socio: solo con el chequeo completo (GuardaEspacio); la barra de secciones va abajo
            navigation<GrafoEspacio>(startDestination = Rutina) {
                pantallaRutina(relleno = relleno)
                pantallaResultados(relleno = relleno)
                pantallaQr(relleno = relleno)
                pantallaCoach(relleno = relleno)
                pantallaComunicados(relleno = relleno)
                pantallaPerfil(relleno = relleno)
            }
        }
    }

    GuardaSesion(navegador = navegador, conectado = conectado, chequeoCompleto = chequeoCompleto)
    if (conectado) GuardaEspacio(navegador = navegador, chequeoCompleto = chequeoCompleto)
}

private fun entrar(): EnterTransition =
    slideInHorizontally(tween(Movimiento.PAGINA, easing = Movimiento.CurvaSalida)) { ancho -> ancho / 12 } +
        fadeIn(tween(Movimiento.PAGINA, easing = Movimiento.CurvaSalida))

private fun salir(): ExitTransition = fadeOut(tween(Movimiento.RAPIDA))
