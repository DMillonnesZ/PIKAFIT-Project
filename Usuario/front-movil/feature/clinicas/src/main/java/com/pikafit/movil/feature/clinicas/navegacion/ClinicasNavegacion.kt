package com.pikafit.movil.feature.clinicas.navegacion

import androidx.compose.foundation.layout.PaddingValues
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.pikafit.movil.core.navegacion.Clinica
import com.pikafit.movil.core.navegacion.Clinicas
import com.pikafit.movil.feature.clinicas.ui.ClinicasRuta
import com.pikafit.movil.feature.clinicas.ui.DetalleClinicaRuta

/**
 * Pantallas de las clínicas. relleno: el espacio que ocupan las barras del Scaffold de la app.
 * onIrAlEspacio: lo decide la app (este módulo no conoce el espacio del socio).
 */
fun NavGraphBuilder.grafoClinicas(
    navegador: NavController,
    relleno: PaddingValues,
    onIrAlEspacio: () -> Unit,
) {
    composable<Clinicas> {
        ClinicasRuta(
            relleno = relleno,
            onAbrirClinica = { navegador.navigate(Clinica(it)) { launchSingleTop = true } },
            onIrAlEspacio = onIrAlEspacio,
        )
    }
    composable<Clinica> {
        DetalleClinicaRuta(relleno = relleno, onVolver = { navegador.popBackStack() })
    }
}
