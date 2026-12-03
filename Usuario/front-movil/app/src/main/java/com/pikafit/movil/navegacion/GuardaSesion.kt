package com.pikafit.movil.navegacion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import com.pikafit.movil.core.navegacion.GrafoAcceso
import com.pikafit.movil.core.navegacion.GrafoSocio

/**
 * Ruta protegida: sin sesión solo se ve el acceso; con sesión, el espacio del socio. Al iniciar o cerrar sesión (o
 * si vence) cambia de grafo y borra la pila, así "atrás" nunca vuelve al login con la sesión abierta ni al revés.
 */
@Composable
fun GuardaSesion(navegador: NavHostController, conectado: Boolean) {
    LaunchedEffect(conectado) {
        val yaEsta = navegador.currentBackStackEntry?.destination?.hierarchy?.any { destino ->
            if (conectado) destino.hasRoute(GrafoSocio::class) else destino.hasRoute(GrafoAcceso::class)
        } == true
        if (yaEsta) return@LaunchedEffect
        val destino: Any = if (conectado) GrafoSocio else GrafoAcceso
        navegador.navigate(destino) { popUpTo(navegador.graph.id) { inclusive = true } }
    }
}
