package com.pikafit.movil.navegacion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.pikafit.movil.core.navegacion.Coach
import com.pikafit.movil.core.navegacion.Comunicados
import com.pikafit.movil.core.navegacion.GrafoEspacio
import com.pikafit.movil.core.navegacion.Perfil
import com.pikafit.movil.core.navegacion.Qr
import com.pikafit.movil.core.navegacion.Resultados
import com.pikafit.movil.core.navegacion.Rutina
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.componentes.BarraSecciones
import com.pikafit.movil.core.ui.componentes.SeccionBarra

/** Una sección del espacio: su nombre e ícono en la barra, su ruta y cómo reconocerla en la pila. */
private class SeccionEspacio(
    val nombre: String,
    val icono: Int,
    val ruta: Any,
    /** Lleva el número de comunicados sin ver. */
    val conNoLeidos: Boolean = false,
    val esta: (NavDestination) -> Boolean,
)

/** Las secciones del espacio del socio, de izquierda a derecha, como en la web. */
private val SECCIONES = listOf(
    SeccionEspacio("Coach IA", R.drawable.ic_coach, Coach) { it.hasRoute<Coach>() },
    SeccionEspacio("Rutina", R.drawable.ic_pesa, Rutina) { it.hasRoute<Rutina>() },
    SeccionEspacio("Resultados", R.drawable.ic_salud, Resultados) { it.hasRoute<Resultados>() },
    SeccionEspacio("QR", R.drawable.ic_qr, Qr) { it.hasRoute<Qr>() },
    SeccionEspacio("Comunicados", R.drawable.ic_campana, Comunicados(), conNoLeidos = true) { it.hasRoute<Comunicados>() },
    SeccionEspacio("Perfil", R.drawable.ic_usuario, Perfil) { it.hasRoute<Perfil>() },
)

/** Está en una pantalla del espacio (lleva la barra de secciones). */
fun NavDestination?.enEspacio(): Boolean = this?.hierarchy?.any { it.hasRoute(GrafoEspacio::class) } == true

/**
 * Barra de secciones del espacio: marca la pantalla actual y, al elegir otra, navega sin apilar pantallas (atrás
 * vuelve a Rutina) y recuerda dónde se quedó en cada una. noLeidos: los comunicados sin ver, sobre la campana.
 */
@Composable
fun BarraEspacio(navegador: NavHostController, noLeidos: Int) {
    val entrada by navegador.currentBackStackEntryAsState()
    val destino = entrada?.destination
    val elegida = SECCIONES.indexOfFirst { seccion -> destino != null && seccion.esta(destino) }
        .takeIf { it >= 0 } ?: 1
    BarraSecciones(
        secciones = SECCIONES.map { SeccionBarra(it.nombre, it.icono, noLeidos = if (it.conNoLeidos) noLeidos else 0) },
        elegida = elegida,
        onElegir = { indice ->
            navegador.navigate(SECCIONES[indice].ruta) {
                popUpTo<Rutina> { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        },
    )
}
