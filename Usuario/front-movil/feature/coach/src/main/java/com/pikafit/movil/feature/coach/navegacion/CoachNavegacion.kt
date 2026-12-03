package com.pikafit.movil.feature.coach.navegacion

import androidx.compose.foundation.layout.PaddingValues
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.pikafit.movil.core.navegacion.Coach
import com.pikafit.movil.feature.coach.ui.CoachRuta

/** Coach IA. relleno: el espacio de las barras de arriba y de abajo. */
fun NavGraphBuilder.pantallaCoach(relleno: PaddingValues) {
    composable<Coach> { CoachRuta(relleno = relleno) }
}
