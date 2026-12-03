package com.pikafit.movil.navegacion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.pikafit.movil.core.navegacion.GrafoEspacio
import com.pikafit.movil.core.navegacion.Qr
import com.pikafit.movil.core.navegacion.Resultados
import com.pikafit.movil.core.navegacion.Rutina
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.componentes.BarraSecciones
import com.pikafit.movil.core.ui.componentes.SeccionBarra

/**
 * Una sección del espacio: su lugar en la barra, su ruta y cómo reconocerla en la pila (null mientras la sección no
 * existe en la app).
 */
private class SeccionEspacio(val barra: SeccionBarra, val ruta: Any? = null, val esta: ((NavDestination) -> Boolean)? = null)

/** Las secciones del espacio del socio, de izquierda a derecha, como en la web. */
private val SECCIONES = listOf(
    SeccionEspacio(SeccionBarra("Coach IA", R.drawable.ic_coach, disponible = false)),
    SeccionEspacio(SeccionBarra("Rutina", R.drawable.ic_pesa), Rutina) { it.hasRoute<Rutina>() },
    SeccionEspacio(SeccionBarra("Resultados", R.drawable.ic_salud), Resultados) { it.hasRoute<Resultados>() },
    SeccionEspacio(SeccionBarra("QR", R.drawable.ic_qr), Qr) { it.hasRoute<Qr>() },
    SeccionEspacio(SeccionBarra("Comunicados", R.drawable.ic_campana, disponible = false)),
    SeccionEspacio(SeccionBarra("Perfil", R.drawable.ic_usuario, disponible = false)),
)

/** Está en una pantalla del espacio (lleva la barra de secciones). */
fun NavDestination?.enEspacio(): Boolean = this?.hierarchy?.any { it.hasRoute(GrafoEspacio::class) } == true

/**
 * Barra de secciones del espacio: marca la pantalla actual y, al elegir otra, navega sin apilar pantallas (atrás
 * vuelve a Rutina) y recuerda dónde se quedó en cada una.
 */
@Composable
fun BarraEspacio(navegador: NavHostController) {
    val entrada by navegador.currentBackStackEntryAsState()
    val destino = entrada?.destination
    val elegida = SECCIONES.indexOfFirst { seccion -> destino != null && seccion.esta?.invoke(destino) == true }
        .takeIf { it >= 0 } ?: 1
    BarraSecciones(
        secciones = SECCIONES.map { it.barra },
        elegida = elegida,
        onElegir = { indice ->
            val ruta = SECCIONES[indice].ruta ?: return@BarraSecciones
            navegador.navigate(ruta) {
                popUpTo<Rutina> { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        },
    )
}
