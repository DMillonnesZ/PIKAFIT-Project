package com.pikafit.movil.navegacion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.pikafit.movil.core.navegacion.Clinicas
import com.pikafit.movil.core.navegacion.GrafoEspacio

/**
 * Ruta protegida del espacio del socio: solo con el chequeo general completo. Si deja de estarlo (sus resultados
 * vencen, los borra o el back responde que el chequeo está pendiente), vuelve a las clínicas, donde ve qué le falta.
 */
@Composable
fun GuardaEspacio(navegador: NavHostController, chequeoCompleto: Boolean) {
    val entrada by navegador.currentBackStackEntryAsState()
    val enEspacio = entrada?.destination.enEspacio()
    LaunchedEffect(enEspacio, chequeoCompleto) {
        if (enEspacio && !chequeoCompleto) {
            navegador.navigate(Clinicas) { popUpTo<GrafoEspacio> { inclusive = true } }
        }
    }
}
