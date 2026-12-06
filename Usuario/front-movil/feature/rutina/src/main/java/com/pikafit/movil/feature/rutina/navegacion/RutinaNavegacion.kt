package com.pikafit.movil.feature.rutina.navegacion

import androidx.compose.foundation.layout.PaddingValues
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.pikafit.movil.core.navegacion.Rutina
import com.pikafit.movil.feature.rutina.ui.RutinaRuta

/** Rutina de hoy. relleno: el espacio de las barras de arriba y de abajo. */
fun NavGraphBuilder.pantallaRutina(relleno: PaddingValues) {
    composable<Rutina> { RutinaRuta(relleno = relleno) }
}
