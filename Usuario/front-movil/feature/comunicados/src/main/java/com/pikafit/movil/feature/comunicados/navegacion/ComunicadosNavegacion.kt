package com.pikafit.movil.feature.comunicados.navegacion

import androidx.compose.foundation.layout.PaddingValues
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.pikafit.movil.core.navegacion.Comunicados
import com.pikafit.movil.feature.comunicados.ui.ComunicadosRuta

/** Comunicados. relleno: el espacio de las barras de arriba y de abajo. */
fun NavGraphBuilder.pantallaComunicados(relleno: PaddingValues) {
    composable<Comunicados> { ComunicadosRuta(relleno = relleno) }
}
