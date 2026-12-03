package com.pikafit.movil.feature.clinicas.navegacion

import androidx.compose.foundation.layout.PaddingValues
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.pikafit.movil.core.navegacion.Clinicas
import com.pikafit.movil.feature.clinicas.ui.ClinicasRuta

/** Pantallas de las clínicas. relleno: el espacio que ocupan las barras del Scaffold de la app. */
fun NavGraphBuilder.grafoClinicas(relleno: PaddingValues) {
    composable<Clinicas> {
        ClinicasRuta(relleno = relleno)
    }
}
