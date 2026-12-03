package com.pikafit.movil.feature.acceso.navegacion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import com.pikafit.movil.core.navegacion.ActivacionVencida
import com.pikafit.movil.core.navegacion.ActivarCuenta
import com.pikafit.movil.core.navegacion.ContrasenaActualizada
import com.pikafit.movil.core.navegacion.CrearContrasena
import com.pikafit.movil.core.navegacion.GrafoAcceso
import com.pikafit.movil.core.navegacion.GrafoActivacion
import com.pikafit.movil.core.navegacion.GrafoRecuperacion
import com.pikafit.movil.core.navegacion.IniciarSesion
import com.pikafit.movil.core.navegacion.NuevaContrasena
import com.pikafit.movil.core.navegacion.RecuperacionVencida
import com.pikafit.movil.core.navegacion.RecuperarAcceso
import com.pikafit.movil.core.navegacion.VerificarCodigo
import com.pikafit.movil.feature.acceso.di.DependenciasAcceso
import com.pikafit.movil.feature.acceso.presentacion.activar.ActivarCuentaViewModelFactory
import com.pikafit.movil.feature.acceso.presentacion.codigo.VerificarCodigoViewModelFactory
import com.pikafit.movil.feature.acceso.presentacion.contrasena.NuevaContrasenaViewModelFactory
import com.pikafit.movil.feature.acceso.presentacion.flujo.FlujoCuentaViewModel
import com.pikafit.movil.feature.acceso.presentacion.flujo.FlujoCuentaViewModelFactory
import com.pikafit.movil.feature.acceso.presentacion.flujo.ModoFlujo
import com.pikafit.movil.feature.acceso.presentacion.iniciarsesion.IniciarSesionViewModelFactory
import com.pikafit.movil.feature.acceso.presentacion.recuperar.RecuperarAccesoViewModelFactory
import com.pikafit.movil.feature.acceso.ui.ActivarCuentaRuta
import com.pikafit.movil.feature.acceso.ui.AutorizacionVencidaPantalla
import com.pikafit.movil.feature.acceso.ui.ContrasenaActualizadaPantalla
import com.pikafit.movil.feature.acceso.ui.IniciarSesionRuta
import com.pikafit.movil.feature.acceso.ui.NuevaContrasenaRuta
import com.pikafit.movil.feature.acceso.ui.RecuperarAccesoRuta
import com.pikafit.movil.feature.acceso.ui.VerificarCodigoRuta

/**
 * Grafo del acceso: qué pantalla va en cada ruta y a dónde lleva cada acción. Las pantallas no conocen las rutas
 * (reciben callbacks) y el NavHost de la app solo agrega este grafo.
 */
fun NavGraphBuilder.grafoAcceso(navegador: NavController, dependencias: DependenciasAcceso) {
    navigation<GrafoAcceso>(startDestination = IniciarSesion) {
        composable<IniciarSesion> {
            IniciarSesionRuta(
                factory = IniciarSesionViewModelFactory(dependencias.sesion),
                onRecuperar = { navegador.navigate(GrafoRecuperacion) },
                onActivar = { correo -> navegador.navigate(GrafoActivacion(correo)) },
            )
        }
        grafoRecuperacion(navegador, dependencias)
        grafoActivacion(navegador, dependencias)
        composable<ContrasenaActualizada> {
            ContrasenaActualizadaPantalla(onIniciarSesion = navegador::volverAlInicioDeSesion)
        }
    }
}

/** Recuperar la contraseña: correo → código → nueva contraseña. Los pasos comparten el FlujoCuentaViewModel. */
private fun NavGraphBuilder.grafoRecuperacion(navegador: NavController, dependencias: DependenciasAcceso) {
    navigation<GrafoRecuperacion>(startDestination = RecuperarAcceso) {
        composable<RecuperarAcceso> { entrada ->
            val flujo = navegador.flujo<GrafoRecuperacion>(entrada)
            val datos by flujo.datos.collectAsStateWithLifecycle()
            RecuperarAccesoRuta(
                factory = RecuperarAccesoViewModelFactory(dependencias.cuenta, datos.correo),
                onCodigoEnviado = { correo ->
                    flujo.codigoEnviado(correo)
                    navegador.navigate(VerificarCodigo)
                },
                onVolver = navegador::volverAlInicioDeSesion,
            )
        }
        composable<VerificarCodigo> { entrada ->
            val flujo = navegador.flujo<GrafoRecuperacion>(entrada)
            val datos by flujo.datos.collectAsStateWithLifecycle()
            // Sin correo no hay código que verificar: vuelve al paso 1
            if (datos.correo.isBlank()) {
                VolverA { navegador.popBackStack<RecuperarAcceso>(inclusive = false) }
                return@composable
            }
            VerificarCodigoRuta(
                factory = VerificarCodigoViewModelFactory(dependencias.cuenta, datos.correo),
                onVerificado = { correo, autorizacion ->
                    flujo.codigoVerificado(correo, autorizacion)
                    navegador.navigate(NuevaContrasena)
                },
                onReenviado = flujo::codigoEnviado,
                onOtroCorreo = { navegador.popBackStack<RecuperarAcceso>(inclusive = false) },
                onVolver = navegador::volverAlInicioDeSesion,
            )
        }
        composable<NuevaContrasena> { entrada ->
            val flujo = navegador.flujo<GrafoRecuperacion>(entrada)
            val datos by flujo.datos.collectAsStateWithLifecycle()
            val autorizacion = datos.autorizacion
            if (autorizacion == null) {
                VolverA { navegador.popBackStack<RecuperarAcceso>(inclusive = false) }
                return@composable
            }
            NuevaContrasenaRuta(
                factory = NuevaContrasenaViewModelFactory(
                    dependencias.cuenta, dependencias.sesion, ModoFlujo.Recuperacion, autorizacion,
                ),
                onActualizada = {
                    navegador.navigate(ContrasenaActualizada) { popUpTo<GrafoRecuperacion> { inclusive = true } }
                },
                onVencida = { navegador.navigate(RecuperacionVencida) { popUpTo<NuevaContrasena> { inclusive = true } } },
                onVolver = navegador::volverAlInicioDeSesion,
            )
        }
        composable<RecuperacionVencida> {
            AutorizacionVencidaPantalla(
                modo = ModoFlujo.Recuperacion,
                onReintentar = { navegador.popBackStack<RecuperarAcceso>(inclusive = false) },
                onVolver = navegador::volverAlInicioDeSesion,
            )
        }
    }
}

/** Activar la cuenta: correo y código → crear la contraseña. Al terminar se abre la sesión. */
private fun NavGraphBuilder.grafoActivacion(navegador: NavController, dependencias: DependenciasAcceso) {
    navigation<GrafoActivacion>(startDestination = ActivarCuenta) {
        composable<ActivarCuenta> { entrada ->
            val flujo = navegador.flujoActivacion(entrada)
            val datos by flujo.datos.collectAsStateWithLifecycle()
            ActivarCuentaRuta(
                factory = ActivarCuentaViewModelFactory(dependencias.cuenta, datos.correo),
                onVerificado = { correo, autorizacion ->
                    flujo.codigoVerificado(correo, autorizacion)
                    navegador.navigate(CrearContrasena)
                },
                onVolver = navegador::volverAlInicioDeSesion,
            )
        }
        composable<CrearContrasena> { entrada ->
            val flujo = navegador.flujoActivacion(entrada)
            val datos by flujo.datos.collectAsStateWithLifecycle()
            val autorizacion = datos.autorizacion
            if (autorizacion == null) {
                VolverA { navegador.popBackStack<ActivarCuenta>(inclusive = false) }
                return@composable
            }
            // Al activarse se abre la sesión: la navegación de la app lo lleva a su inicio
            NuevaContrasenaRuta(
                factory = NuevaContrasenaViewModelFactory(
                    dependencias.cuenta, dependencias.sesion, ModoFlujo.Activacion, autorizacion,
                ),
                onActualizada = {},
                onVencida = { navegador.navigate(ActivacionVencida) { popUpTo<CrearContrasena> { inclusive = true } } },
                onVolver = navegador::volverAlInicioDeSesion,
            )
        }
        composable<ActivacionVencida> {
            AutorizacionVencidaPantalla(
                modo = ModoFlujo.Activacion,
                onReintentar = { navegador.popBackStack<ActivarCuenta>(inclusive = false) },
                onVolver = navegador::volverAlInicioDeSesion,
            )
        }
    }
}

/** El ViewModel que comparten los pasos de un flujo: vive en la entrada del grafo, no en la de cada pantalla. */
@Composable
private inline fun <reified G : Any> NavController.flujo(
    entrada: NavBackStackEntry,
    correoInicial: String = "",
): FlujoCuentaViewModel {
    val padre = remember(entrada) { getBackStackEntry<G>() }
    return viewModel(viewModelStoreOwner = padre, factory = FlujoCuentaViewModelFactory(correoInicial))
}

/** El flujo de la activación arranca con el correo que trae la ruta (desde el aviso del login). */
@Composable
private fun NavController.flujoActivacion(entrada: NavBackStackEntry): FlujoCuentaViewModel {
    val correo = remember(entrada) { getBackStackEntry<GrafoActivacion>().toRoute<GrafoActivacion>().correo }
    return flujo<GrafoActivacion>(entrada, correo)
}

/** Navega una sola vez al entrar (para pasos abiertos sin los datos del paso anterior). */
@Composable
private fun VolverA(accion: () -> Unit) {
    LaunchedEffect(Unit) { accion() }
}

/** Vuelve al login quitando de la pila los pasos de la recuperación o la activación. */
private fun NavController.volverAlInicioDeSesion() {
    if (!popBackStack<IniciarSesion>(inclusive = false)) {
        navigate(IniciarSesion) { popUpTo<GrafoAcceso> { inclusive = false } }
    }
}
