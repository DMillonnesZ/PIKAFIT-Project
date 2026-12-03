package com.pikafit.movil.navegacion

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.navigation
import com.pikafit.movil.core.navegacion.Clinicas
import com.pikafit.movil.core.navegacion.GrafoAcceso
import com.pikafit.movil.core.navegacion.GrafoSocio
import com.pikafit.movil.di.ContenedorApp
import com.pikafit.movil.feature.acceso.navegacion.grafoAcceso
import com.pikafit.movil.feature.clinicas.navegacion.grafoClinicas

/**
 * Solo une los grafos de cada sección: las rutas viven en core:navegacion y cada sección declara sus pantallas en su
 * propio archivo de navegación. GuardaSesion cambia de grafo cuando la sesión se abre o se cierra.
 */
@Composable
fun PikaFitNavHost(
    navegador: NavHostController,
    contenedor: ContenedorApp,
    conectado: Boolean,
    relleno: PaddingValues,
) {
    // El inicio se fija una vez: después los cambios de sesión los hace GuardaSesion sin rearmar el grafo
    val inicio: Any = remember { if (conectado) GrafoSocio else GrafoAcceso }

    NavHost(navController = navegador, startDestination = inicio) {
        grafoAcceso(navegador = navegador, dependencias = contenedor)
        navigation<GrafoSocio>(startDestination = Clinicas) {
            grafoClinicas(dependencias = contenedor, relleno = relleno)
        }
    }

    GuardaSesion(navegador = navegador, conectado = conectado)
}
